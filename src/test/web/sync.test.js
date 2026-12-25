// Tests of the web UI's sync client. Run with: node --test src/test/web/*.test.js
//
// By default they run against a small stand-in for the server. With POCKETSYNC_URL set to the address of a
// running server, for example http://localhost:8080, the tests that need no special server run against it.

import assert from "node:assert/strict";
import {test} from "node:test";
import {moveCategory, sortCategories} from "../../main/resources/web/assets/categories.js";
import {
    formatShareCode, hasChanges, mergeField, mergeItem, newId, parseListId, parseShareCode, Store, visibleItems,
} from "../../main/resources/web/assets/model.js";
import {SyncClient} from "../../main/resources/web/assets/sync.js";

const MINUTE = 60_000;
const REAL_SERVER = process.env.POCKETSYNC_URL;

class MemoryStorage {
    #values = new Map();
    get length() { return this.#values.size; }
    key(index) { return [...this.#values.keys()][index]; }
    getItem(key) { return this.#values.get(key) ?? null; }
    setItem(key, value) { this.#values.set(key, String(value)); }
    removeItem(key) { this.#values.delete(key); }
}

/** Answers like the server, as far as the client can tell. */
class FakeServer {
    lists = new Map();
    codes = new Map();
    requests = [];
    now = Date.now;

    fetch = async (url, {method, body}) => {
        const id = url.match(/lists\/([^/]+)/)?.[1];
        const sent = body && JSON.parse(body);
        this.requests.push({method, body: sent});
        const answer = (status, json) => ({status, ok: status < 300, text: async () => json ? JSON.stringify(json) : ""});
        const fail = (status, error) => answer(status, {error, message: error, serverTime: this.now()});

        const queued = this.failNext;
        this.failNext = null;
        if (queued === "network") throw new TypeError("fetch failed");
        if (queued) return fail(...queued);

        const code = url.match(/share-codes\/([^/]+)/)?.[1];
        if (code) return this.codes.has(code) ? answer(200, {listId: this.codes.get(code)}) : fail(404, "SHARE_CODE_NOT_FOUND");
        if (url.endsWith("/share-code")) {
            if (!this.lists.has(id)) return fail(404, "LIST_NOT_FOUND");
            const made = String(48291357 + this.codes.size);
            this.codes.set(made, id);
            return answer(200, {code: made, expiresAt: this.now() + 1440 * MINUTE});
        }

        if (method === "DELETE") return this.lists.delete(id) ? answer(204) : fail(404, "LIST_NOT_FOUND");
        const fields = [sent.name, sent.categoryOrder, ...(sent.items ?? []).flatMap((item) => Object.values(item))];
        if (fields.some((field) => field?.hlc?.physicalTime > this.now() + 5 * MINUTE)) return fail(422, "CLOCK_AHEAD");

        let list = this.lists.get(id);
        if (!list) {
            if (method !== "PUT") return fail(404, "LIST_NOT_FOUND");
            list = {version: 0, purged: 0, name: null, categoryOrder: null, items: new Map(), versions: new Map()};
            this.lists.set(id, list);
        }
        if (sent.since < list.purged || sent.since > list.version) return fail(409, "RESYNC_REQUIRED");

        if (Object.keys(sent).some((key) => key !== "since" && key !== "items") || sent.items?.length) list.version++;
        list.name = mergeField(list.name, sent.name);
        list.categoryOrder = mergeField(list.categoryOrder, sent.categoryOrder);
        for (const item of sent.items ?? []) {
            list.items.set(item.id, mergeItem(list.items.get(item.id), item));
            list.versions.set(item.id, list.version);
        }
        const items = [...list.items.values()].filter((item) => list.versions.get(item.id) > (sent.since ?? 0));
        return answer(200, {
            cursor: list.version, serverTime: this.now(), name: list.name, items,
            ...(list.categoryOrder && {categoryOrder: list.categoryOrder}),
        });
    };
}

class Browser {
    constructor(server, {clockError = 0, storage = new MemoryStorage()} = {}) {
        this.store = new Store(storage, () => Date.now() + clockError);
        this.client = new SyncClient({
            store: this.store,
            base: REAL_SERVER ? `${REAL_SERVER}/api/v2/` : "/api/v2/",
            fetch: REAL_SERVER ? fetch : server.fetch,
        });
    }

    add(listId, name, category = "So") {
        return this.store.addItem(listId, {name, category, amount: "1", unit: "x"});
    }

    names(listId) {
        return visibleItems(this.store.get(listId)).map((item) => item.name.value).sort();
    }
}

async function sharedList(first, second, ...names) {
    const id = first.store.createList("Groceries");
    const items = names.map((name) => first.add(id, name));
    await first.client.sync(id);
    await second.client.join(id);
    return [id, ...items];
}

test("a list is shared, joined and changed on both sides", async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const [id, milk] = await sharedList(a, b, "Milk");
    assert.deepEqual(b.names(id), ["Milk"]);
    assert.equal(hasChanges(a.store.get(id)), false);

    b.add(id, "Bread");
    b.store.editItems(id, [milk], {checked: true});
    a.store.editItems(id, [milk], {amount: "2"});
    a.store.renameList(id, "Weekend");
    a.store.setCategoryOrder(id, ["Km", "So"]);
    assert.equal(hasChanges(a.store.get(id)), true);

    await b.client.sync(id);
    await a.client.sync(id);
    await b.client.sync(id);

    for (const {store} of [a, b]) {
        const list = store.get(id);
        assert.equal(list.name.value, "Weekend");
        assert.deepEqual(list.categoryOrder.value, ["Km", "So"]);
        assert.equal(list.items[milk].checked.value, true);
        assert.equal(list.items[milk].amount.value, "2");
        assert.equal(hasChanges(list), false);
    }
    assert.deepEqual(a.names(id), ["Bread", "Milk"]);
});

test("a deletion reaches the other side and can be undone", async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const [id, milk] = await sharedList(a, b, "Milk");

    a.store.editItems(id, [milk], {deleted: true});
    await a.client.sync(id);
    await b.client.sync(id);
    assert.deepEqual(b.names(id), []);

    a.store.editItems(id, [milk], {deleted: false});
    await a.client.sync(id);
    await b.client.sync(id);
    assert.deepEqual(b.names(id), ["Milk"]);
});

test("a device whose clock is far ahead can still share a list and does not win every conflict", async () => {
    const server = new FakeServer();
    const [fast, right] = [new Browser(server, {clockError: 60 * MINUTE}), new Browser(server)];
    const [id, milk] = await sharedList(fast, right, "Milk");

    right.store.editItems(id, [milk], {name: "Oat milk"});
    await right.client.sync(id);
    await fast.client.sync(id);
    assert.deepEqual(fast.names(id), ["Oat milk"]);
});

test("a device whose clock is behind still stamps later than what it has seen", async () => {
    const server = new FakeServer();
    const [right, slow] = [new Browser(server), new Browser(server, {clockError: -60 * MINUTE})];
    const [id, milk] = await sharedList(right, slow, "Milk");

    slow.store.editItems(id, [milk], {name: "Oat milk"});
    await slow.client.sync(id);
    await right.client.sync(id);
    assert.deepEqual(right.names(id), ["Oat milk"]);
});

test("a list deleted for everyone is kept as a copy and can be shared again", async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const [id, , bread] = await sharedList(a, b, "Milk", "Bread");
    b.store.editItems(id, [bread], {deleted: true});
    await b.client.sync(id);

    await a.client.deleteForEveryone(id);
    assert.equal(a.store.get(id), null);

    await b.client.sync(id);
    assert.equal(b.store.get(id).gone, true);
    assert.deepEqual(b.names(id), ["Milk"]);
    await assert.rejects(a.client.join(id), {code: "LIST_NOT_FOUND"});

    b.store.reshare(id);
    await b.client.sync(id);
    await a.client.join(id);
    assert.deepEqual(a.names(id), ["Milk"]);
});

test("two tabs share one storage without losing a change", async () => {
    const server = new FakeServer();
    const storage = new MemoryStorage();
    const [tab1, tab2] = [new Browser(server, {storage}), new Browser(server, {storage})];
    const id = tab1.store.createList("Groceries");
    tab1.add(id, "Milk");
    tab2.add(id, "Bread");
    await Promise.all([tab1.client.sync(id), tab2.client.sync(id)]);
    assert.deepEqual(tab1.names(id), ["Bread", "Milk"]);
    assert.equal(hasChanges(tab1.store.get(id)), false);
});

const offline = {skip: REAL_SERVER ? "needs the stand-in server" : false};

test("a change made while a sync is under way is not marked as sent", offline, async () => {
    const server = new FakeServer();
    const a = new Browser(server);
    const id = a.store.createList("Groceries");
    const milk = a.add(id, "Milk");
    await a.client.sync(id);

    a.store.editItems(id, [milk], {amount: "2"});
    const list = a.store.get(id);
    const sent = Store.request(list);
    a.store.editItems(id, [milk], {amount: "3", checked: true});
    const answer = await server.fetch(`lists/${id}/sync`, {method: "POST", body: JSON.stringify(sent)});
    a.store.applyResponse(id, sent, JSON.parse(await answer.text()));

    assert.deepEqual(a.store.get(id).dirty.items[milk].sort(), ["amount", "checked"]);
    assert.equal(a.store.get(id).items[milk].amount.value, "3");
});

test("changes survive a server that cannot be reached and are sent later", offline, async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const [id] = await sharedList(a, b, "Milk");
    a.add(id, "Bread");
    server.failNext = "network";
    await assert.rejects(a.client.sync(id), {code: "UNREACHABLE"});
    assert.equal(hasChanges(a.store.get(id)), true);

    await a.client.sync(id);
    await b.client.sync(id);
    assert.deepEqual(b.names(id), ["Bread", "Milk"]);
});

test("a busy server is asked again", offline, async () => {
    const server = new FakeServer();
    const a = new Browser(server);
    const id = a.store.createList("Groceries");
    server.failNext = [503, "BUSY"];
    await a.client.sync(id);
    assert.equal(hasChanges(a.store.get(id)), false);
});

test("a resync drops what the server forgot but keeps items added here", offline, async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const [id, milk, bread] = await sharedList(a, b, "Milk", "Bread");

    // While b is away, Milk is deleted and the server drops the tombstone.
    server.lists.get(id).items.delete(milk);
    server.lists.get(id).version = 9;
    server.lists.get(id).purged = 8;
    b.store.editItems(id, [milk], {checked: true});
    b.store.editItems(id, [bread], {checked: true});
    b.add(id, "Butter");

    await b.client.sync(id);
    assert.deepEqual(b.names(id), ["Bread", "Butter"]);
    assert.equal(server.lists.get(id).items.has(milk), false);
    assert.equal(server.lists.get(id).items.get(bread).checked.value, true);
    assert.equal(server.lists.get(id).items.size, 2);
});

test("an idle sync sends nothing but the cursor", offline, async () => {
    const server = new FakeServer();
    const a = new Browser(server);
    const id = a.store.createList("Groceries");
    a.add(id, "Milk");
    await a.client.sync(id);
    await a.client.sync(id);
    assert.deepEqual(server.requests.at(-1).body, {since: 1, items: []});
});

test("the merge breaks ties like the server", () => {
    const hlc = {physicalTime: 1, logicalCounter: 0, nodeId: "a"};
    const wins = (greater, smaller) => {
        assert.deepEqual(mergeField({value: greater, hlc}, {value: smaller, hlc}).value, greater);
        assert.deepEqual(mergeField({value: smaller, hlc}, {value: greater, hlc}).value, greater);
    };
    wins("a", null);
    wins(true, false);
    wins("b", "a");
    wins(["a", "b"], ["a"]);
    wins(["b"], ["a", "b"]);

    const at = (physicalTime, logicalCounter, nodeId) => ({value: nodeId, hlc: {physicalTime, logicalCounter, nodeId}});
    assert.equal(mergeField(at(2, 0, "a"), at(1, 9, "z")).value, "a");
    assert.equal(mergeField(at(1, 10, "a"), at(1, 9, "z")).value, "a");
    assert.equal(mergeField(at(1, 0, "a"), at(1, 0, "Z")).value, "a");
});

test("a list is joined with its share code, even if the server did not have the list yet", async () => {
    const server = new FakeServer();
    const [a, b] = [new Browser(server), new Browser(server)];
    const id = a.store.createList("Groceries");
    a.add(id, "Milk");

    const {code, expiresAt} = await a.client.getShareCode(id);
    assert.match(code, /^[0-9]{8}$/);
    assert.ok(expiresAt > Date.now());
    assert.equal(await b.client.joinByCode(code), id);
    assert.deepEqual(b.names(id), ["Milk"]);

    // Entering the code of a list that is here already just finds it.
    b.add(id, "Bread");
    assert.equal(await b.client.joinByCode(code), id);
    assert.deepEqual(b.names(id), ["Bread", "Milk"]);

    // This code is one digit off.
    const wrong = code.slice(0, 7) + (Number(code[7]) + 1) % 10;
    await assert.rejects(b.client.joinByCode(wrong), {code: "SHARE_CODE_NOT_FOUND"});

    await a.client.deleteForEveryone(id);
    await assert.rejects(a.client.getShareCode(id), {code: "LIST_NOT_FOUND"});
});

test("share codes are understood however they are written", () => {
    for (const text of ["48291357", "4829 1357", " 4829-1357 ", "48 29 13 57", "4829.1357", "4829\u00a01357"]) {
        assert.equal(parseShareCode(text), "48291357", text);
    }
    for (const text of ["", "4829135", "482913578", "4829135a", newId(), `http://localhost:8080/#/join/${newId()}`]) {
        assert.equal(parseShareCode(text), null, text);
    }
    assert.equal(formatShareCode("04291357"), "0429 1357");
    assert.equal(parseShareCode(formatShareCode("04291357")), "04291357");
});

test("ids have the form the server accepts and are found in pasted text", () => {
    const id = newId();
    assert.match(id, /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/);
    assert.equal(parseListId(`Join my list with this code: ${id.toUpperCase()}`), id);
    assert.equal(parseListId(`http://localhost:8080/#/join/${id}`), id);
    assert.equal(parseListId("4829 1357"), null);
});

test("categories follow the list's order, the rest the app's", () => {
    assert.deepEqual(sortCategories(["So", "Ob", "Km"], ["Km", "Xx", "Gt"]), ["Km", "So", "Ob"]);
    assert.deepEqual(moveCategory(["Km", "So", "Ob"], ["Km", "Xx"], "Ob", -1), ["Km", "Ob", "So", "Xx"]);
    assert.equal(moveCategory(["Km", "So"], null, "Km", -1), null);
});
