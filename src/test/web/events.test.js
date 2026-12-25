// Tests of how the web UI listens to events. Run with: node --test src/test/web/*.test.js

import assert from "node:assert/strict";
import {test} from "node:test";
import {ListWatcher, readEvents} from "../../main/resources/web/assets/events.js";
import {Store} from "../../main/resources/web/assets/model.js";
import {SyncClient} from "../../main/resources/web/assets/sync.js";

const chunks = async function* (...texts) {
    for (const text of texts) yield new TextEncoder().encode(text);
};
const collect = async (body) => {
    const events = [];
    for await (const event of readEvents(body)) events.push(event);
    return events;
};
const changed = (cursor) => `event: changed\r\ndata: {"cursor":${cursor}}\r\n\r\n`;
const until = async (condition) => {
    for (let i = 0; !condition(); i++) {
        assert.ok(i < 400, "timed out");
        await new Promise((resolve) => setTimeout(resolve, 5));
    }
};

test("events are read however the stream is cut into pieces", async () => {
    const stream = `: heartbeat\r\n\r\n${changed(1)}: heartbeat\r\n\r\n${changed(2)}event: deleted\ndata: {}\n\n`;
    const expected = [
        {event: "changed", data: {cursor: 1}}, {event: "changed", data: {cursor: 2}}, {event: "deleted", data: {}},
    ];
    assert.deepEqual(await collect(chunks(stream)), expected);
    assert.deepEqual(await collect(chunks(...stream)), expected);
    assert.deepEqual(await collect(chunks(stream, "event: changed\r\ndata: {")), expected);
});

test("a lost connection is made again, a stopped one is not", async () => {
    let opened = 0;
    const seen = [];
    const live = [];
    const watcher = new ListWatcher({
        firstRetry: 1,
        open: async () => {
            opened++;
            if (opened === 1) throw new TypeError("fetch failed");
            if (opened === 2) return {ok: false};
            return {ok: true, body: ReadableStream.from(chunks(changed(opened)))};
        },
        onEvent: (id, event, data) => seen.push([id, data.cursor]),
        onLive: (id, isLive) => live.push(isLive),
    });
    watcher.watch("a");
    await until(() => seen.length >= 2);
    watcher.watch(null);
    const after = opened;
    await new Promise((resolve) => setTimeout(resolve, 60));

    assert.deepEqual(seen.slice(0, 2), [["a", 3], ["a", 4]]);
    assert.deepEqual(live.slice(0, 3), [true, false, true]);
    assert.equal(watcher.live, false);
    assert.equal(opened, after);
});

test("a connection without a sign of life is given up", async () => {
    let opened = 0;
    const watcher = new ListWatcher({
        firstRetry: 1,
        silenceLimit: 20,
        open: (id, signal) => {
            opened++;
            return new Promise((resolve, reject) => signal.addEventListener("abort", () => reject(signal.reason)));
        },
        onEvent: () => {},
    });
    watcher.watch("a");
    await until(() => opened >= 2);
    watcher.watch(null);
});

test("an event leads to a sync only if there is something to fetch or to send", async () => {
    const values = new Map();
    const storage = {
        get length() { return values.size; },
        key: (index) => [...values.keys()][index],
        getItem: (key) => values.get(key) ?? null,
        setItem: (key, value) => values.set(key, value),
        removeItem: (key) => values.delete(key),
    };
    const store = new Store(storage);
    const id = store.createList("Groceries");
    const name = store.get(id).name;
    let requests = 0;
    let answer;
    const client = new SyncClient({
        store,
        fetch: () => {
            requests++;
            return new Promise((resolve) => {
                answer = (cursor) => resolve({
                    status: 200, ok: true, text: async () => JSON.stringify({cursor, serverTime: Date.now(), name, items: []}),
                });
            });
        },
    });

    const syncing = client.sync(id);
    const told = client.syncTo(id, 1); // Overtakes the answer.
    answer(1);
    await Promise.all([syncing, told]);
    assert.equal(requests, 1);

    const toldOfAnother = client.syncTo(id, 2);
    await until(() => requests === 2);
    answer(2);
    await toldOfAnother;
    assert.equal(store.get(id).cursor, 2);

    // A change made offline is sent when the connection is back, although nobody else changed the list.
    store.renameList(id, "Weekend");
    const toldAfterReconnect = client.syncTo(id, 2);
    await until(() => requests === 3);
    answer(3);
    await toldAfterReconnect;
});
