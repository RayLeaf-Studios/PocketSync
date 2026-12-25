// The state of the shared lists in this browser, and how it is changed and merged.
// Follows SYNC_PROTOCOL.md; the section numbers below refer to it.

export const FIELDS = ["name", "category", "suggestedUnit", "amount", "unit", "checked", "deleted"];

const LIST_PREFIX = "pocketsync.list.";
const CLOCK_KEY = "pocketsync.clock";

/**
 * A random UUID in lowercase. crypto.randomUUID() does not exist on pages served over plain HTTP, which is
 * how a server in the home network is usually reached; crypto.getRandomValues() does.
 */
export function newId() {
    const bytes = crypto.getRandomValues(new Uint8Array(16));
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
    return [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join("-");
}

/** Finds the list id in a link, or in a message containing one. Older versions of PocketPlan share the bare id. */
export function parseListId(text) {
    const match = /[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}/i.exec(text);
    return match ? match[0].toLowerCase() : null;
}

/** The digits of a share code, however the user grouped them, or null if it is not one. */
export function parseShareCode(text) {
    const digits = text.replace(/[\s.\-–]/g, "");
    return /^[0-9]{8}$/.test(digits) ? digits : null;
}

/** Shows a share code the way it is told: in two groups of four digits. */
export function formatShareCode(code) {
    return `${code.slice(0, 4)} ${code.slice(4)}`;
}

// --- Merge (section 2) -------------------------------------------------------------------------------

const compare = (a, b) => (a < b ? -1 : a > b ? 1 : 0);

export function compareHlc(a, b) {
    return compare(a.physicalTime, b.physicalTime)
        || compare(a.logicalCounter, b.logicalCounter)
        || compare(a.nodeId, b.nodeId);
}

function compareTied(a, b) {
    // A value that is null may have been left out of the JSON.
    const first = a ?? null;
    const second = b ?? null;
    if (first === second) return 0;
    if (first === null) return -1;
    if (second === null) return 1;
    if (Array.isArray(first)) {
        for (let i = 0; i < Math.min(first.length, second.length); i++) {
            const byElement = compareTied(first[i], second[i]);
            if (byElement) return byElement;
        }
        return first.length - second.length;
    }
    return compare(first, second);
}

export function mergeField(a, b) {
    if (!a) return b ?? null;
    if (!b) return a;
    return (compareHlc(a.hlc, b.hlc) || compareTied(a.value, b.value)) >= 0 ? a : b;
}

export function mergeItem(a, b) {
    if (!a) return b;
    const merged = {id: a.id};
    for (const field of FIELDS) merged[field] = mergeField(a[field], b[field]);
    return merged;
}

// --- Store -------------------------------------------------------------------------------------------

/**
 * Keeps the lists in the browser's storage. Every change reads the list, changes it and writes it back
 * without giving up control in between, so several tabs can work on the same lists.
 *
 * A stored list looks like this:
 *   id, name, categoryOrder, items (by id)   the synced state
 *   cursor                                   from the last sync, null before the first one
 *   shared                                   the server has confirmed that it holds the list
 *   gone                                     the server no longer has the list
 *   dirty: {items: {id: [field]}, name, categoryOrder}   what was written here since the last sync
 *   unsynced: [id]                           items added here that never reached the server
 */
export class Store {
    /**
     * @param storage localStorage or something that behaves like it.
     * @param now Returns this device's time in milliseconds.
     * @param nodeId Every page load is a node of its own, so two tabs never create the same timestamp.
     */
    constructor(storage, now = Date.now, nodeId = newId()) {
        this.storage = storage;
        this.now = now;
        this.nodeId = nodeId;
    }

    ids() {
        const ids = [];
        for (let i = 0; i < this.storage.length; i++) {
            const key = this.storage.key(i);
            if (key.startsWith(LIST_PREFIX)) ids.push(key.slice(LIST_PREFIX.length));
        }
        return ids;
    }

    lists() {
        return this.ids().map((id) => this.get(id))
            .sort((a, b) => a.name.value.localeCompare(b.name.value) || compare(a.id, b.id));
    }

    get(id) {
        const json = this.storage.getItem(LIST_PREFIX + id);
        return json === null ? null : JSON.parse(json);
    }

    put(list) {
        this.storage.setItem(LIST_PREFIX + list.id, JSON.stringify(list));
    }

    remove(id) {
        this.storage.removeItem(LIST_PREFIX + id);
    }

    update(id, change) {
        const list = this.get(id);
        if (!list) return;
        change(list);
        this.put(list);
    }

    // --- Clock (section 3) ---

    #clock() {
        return JSON.parse(this.storage.getItem(CLOCK_KEY))
            ?? {time: 0, counter: 0, seenTime: 0, seenCounter: 0, offset: 0};
    }

    #saveClock(clock) {
        this.storage.setItem(CLOCK_KEY, JSON.stringify(clock));
    }

    #stamp() {
        const clock = this.#clock();
        const now = Math.round(this.now() + clock.offset);
        if (now > clock.time) {
            clock.time = now;
            clock.counter = 0;
        } else {
            clock.counter++;
        }
        this.#saveClock(clock);
        return {physicalTime: clock.time, logicalCounter: clock.counter, nodeId: this.nodeId};
    }

    #observe(body) {
        const clock = this.#clock();
        const later = (hlc, time, counter) =>
            hlc.physicalTime > time || (hlc.physicalTime === time && hlc.logicalCounter > counter);
        const fields = [body.name, body.categoryOrder, ...body.items.flatMap((item) => FIELDS.map((f) => item[f]))];

        for (const field of fields) {
            if (!field) continue;
            if (later(field.hlc, clock.seenTime, clock.seenCounter)) {
                clock.seenTime = field.hlc.physicalTime;
                clock.seenCounter = field.hlc.logicalCounter;
            }
        }
        if (later({physicalTime: clock.seenTime, logicalCounter: clock.seenCounter}, clock.time, clock.counter)) {
            clock.time = clock.seenTime;
            clock.counter = clock.seenCounter;
        }
        this.#saveClock(clock);
    }

    /** Remembers how far this device's clock is off. */
    setServerTime(serverTime, deviceTime) {
        const clock = this.#clock();
        clock.offset = serverTime - deviceTime;
        this.#saveClock(clock);
    }

    /**
     * The server refused timestamps that lie in its future. Takes the clock back to the latest timestamp
     * that is known to be good and gives the refused writes new ones.
     */
    restampFutureWrites() {
        const clock = this.#clock();
        clock.time = clock.seenTime;
        clock.counter = clock.seenCounter;
        this.#saveClock(clock);

        const present = this.now() + clock.offset;
        const restamp = (field) => {
            if (field.hlc.physicalTime > present) field.hlc = this.#stamp();
        };

        for (const id of this.ids()) {
            this.update(id, (list) => {
                if (list.dirty.name) restamp(list.name);
                if (list.dirty.categoryOrder) restamp(list.categoryOrder);
                for (const [itemId, fields] of Object.entries(list.dirty.items)) {
                    fields.forEach((field) => restamp(list.items[itemId][field]));
                }
            });
        }
    }

    // --- Local writes (section 3) ---

    createList(name) {
        const list = {
            id: newId(),
            name: {value: name, hlc: this.#stamp()},
            categoryOrder: null,
            items: {},
            cursor: null,
            shared: false,
            gone: false,
            dirty: {items: {}, name: true, categoryOrder: false},
            unsynced: [],
        };
        this.put(list);
        return list.id;
    }

    renameList(id, name) {
        this.update(id, (list) => {
            if (list.name.value === name) return;
            list.name = {value: name, hlc: this.#stamp()};
            list.dirty.name = true;
        });
    }

    setCategoryOrder(id, order) {
        this.update(id, (list) => {
            list.categoryOrder = {value: order, hlc: this.#stamp()};
            list.dirty.categoryOrder = true;
        });
    }

    addItem(listId, {name, category, amount, unit}) {
        const values = {name, category, suggestedUnit: null, amount, unit, checked: false, deleted: false};
        const item = {id: newId()};
        for (const field of FIELDS) item[field] = {value: values[field], hlc: this.#stamp()};

        this.update(listId, (list) => {
            list.items[item.id] = item;
            list.dirty.items[item.id] = [...FIELDS];
            list.unsynced.push(item.id);
        });
        return item.id;
    }

    /** Writes the given values to each of the items, stamping only the fields whose value changes. */
    editItems(listId, itemIds, values) {
        this.update(listId, (list) => {
            for (const itemId of itemIds) {
                const item = list.items[itemId];
                if (!item) continue;
                for (const [field, value] of Object.entries(values)) {
                    if ((item[field].value ?? null) === value) continue;
                    item[field] = {value, hlc: this.#stamp()};
                    const dirty = (list.dirty.items[itemId] ??= []);
                    if (!dirty.includes(field)) dirty.push(field);
                }
            }
        });
    }

    /** Prepares a list the server no longer has for being shared again, without its deleted items. */
    reshare(id) {
        this.update(id, (list) => {
            for (const item of Object.values(list.items)) {
                if (item.deleted.value) {
                    delete list.items[item.id];
                    delete list.dirty.items[item.id];
                }
            }
            list.unsynced = Object.keys(list.items);
            list.cursor = null;
            list.shared = false;
            list.gone = false;
        });
    }

    // --- Syncing (sections 5 and 7) ---

    /** Stores a list that was fetched as a whole. */
    addFetched(id, body) {
        this.#observe(body);
        this.put({
            id,
            name: body.name,
            categoryOrder: body.categoryOrder ?? null,
            items: Object.fromEntries(body.items.map((item) => [item.id, item])),
            cursor: body.cursor,
            shared: true,
            gone: false,
            dirty: {items: {}, name: false, categoryOrder: false},
            unsynced: [],
        });
    }

    /** What has to be sent for the list: everything if the server does not have it yet, else the changes. */
    static request(list) {
        if (!list.shared) {
            const body = {name: list.name, items: Object.values(list.items)};
            if (list.categoryOrder) body.categoryOrder = list.categoryOrder;
            return body;
        }
        const body = {since: list.cursor, items: Object.keys(list.dirty.items).map((id) => list.items[id])};
        if (list.dirty.name) body.name = list.name;
        if (list.dirty.categoryOrder) body.categoryOrder = list.categoryOrder;
        return body;
    }

    /** Merges an answer into the list, which may have been changed again since the request was made. */
    applyResponse(id, sent, body) {
        this.#observe(body);
        this.update(id, (list) => {
            const wasSent = (current, before) => before && compareHlc(current.hlc, before.hlc) === 0;

            if (wasSent(list.name, sent.name)) list.dirty.name = false;
            if (list.categoryOrder && wasSent(list.categoryOrder, sent.categoryOrder)) list.dirty.categoryOrder = false;
            for (const before of sent.items) {
                const dirty = list.dirty.items[before.id];
                if (!dirty) continue;
                const left = dirty.filter((field) => !wasSent(list.items[before.id][field], before[field]));
                if (left.length) list.dirty.items[before.id] = left;
                else delete list.dirty.items[before.id];
            }
            const sentIds = new Set(sent.items.map((item) => item.id));
            list.unsynced = list.unsynced.filter((itemId) => !sentIds.has(itemId));

            mergeInto(list, body);
            // Another tab may have synced in the meantime and be further already.
            list.cursor = Math.max(list.cursor ?? 0, body.cursor);
            list.shared = true;
            list.gone = false;
        });
    }

    /** The server cannot serve the list's cursor: drops what it no longer has and takes over the rest. */
    applyResync(id, body) {
        this.#observe(body);
        this.update(id, (list) => {
            const keep = new Set([...body.items.map((item) => item.id), ...list.unsynced]);
            for (const itemId of Object.keys(list.items)) {
                if (keep.has(itemId)) continue;
                delete list.items[itemId];
                delete list.dirty.items[itemId];
            }
            mergeInto(list, body);
            list.cursor = body.cursor;
        });
    }
}

function mergeInto(list, body) {
    list.name = mergeField(list.name, body.name);
    list.categoryOrder = mergeField(list.categoryOrder, body.categoryOrder);
    for (const item of body.items) list.items[item.id] = mergeItem(list.items[item.id], item);
}

export function hasChanges(list) {
    return !list.shared || list.dirty.name || list.dirty.categoryOrder || Object.keys(list.dirty.items).length > 0;
}

export function visibleItems(list) {
    return Object.values(list.items).filter((item) => !item.deleted.value);
}
