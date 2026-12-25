// Exchanges the stored lists with the server (SYNC_PROTOCOL.md, sections 4 to 7).

import {hasChanges, Store} from "./model.js";

const MAX_ATTEMPTS = 5;

/** `code` is the server's error code, or "UNAUTHORIZED", "UNREACHABLE" or "UNEXPECTED". */
export class SyncError extends Error {
    constructor(code, message) {
        super(message);
        this.code = code;
    }
}

export class SyncClient {
    #running = new Map();

    /**
     * @param store The [Store] to sync.
     * @param base The address of the API, ending with a slash.
     * @param getToken Returns the access token, if there is one.
     */
    constructor({store, base = "api/v2/", getToken = () => null, fetch = globalThis.fetch.bind(globalThis)}) {
        this.store = store;
        this.base = base;
        this.getToken = getToken;
        this.fetch = fetch;
    }

    /**
     * Syncs a list. If that list is being synced already, it is synced once more afterwards, so that
     * changes made in the meantime are sent as well.
     */
    sync(id) {
        const running = this.#running.get(id);
        if (running) {
            running.again = true;
            return running.promise;
        }

        const run = {again: false};
        this.#running.set(id, run);
        run.promise = (async () => {
            try {
                do {
                    run.again = false;
                    await this.#syncOnce(id);
                } while (run.again);
            } finally {
                this.#running.delete(id);
            }
        })();
        return run.promise;
    }

    /**
     * Syncs a list after the server told its cursor. Does nothing if the list is at this cursor already,
     * which it is after an event about its own change, and has nothing to send. It can have something to send
     * when the connection is back after a change was made offline.
     */
    async syncTo(id, cursor) {
        // The event may be faster than the answer to the sync that caused it.
        await this.#running.get(id)?.promise.catch(() => {});
        const list = this.store.get(id);
        if (list && (list.cursor !== cursor || hasChanges(list))) await this.sync(id);
    }

    /** Opens the stream of events about a list. */
    openEvents(id, signal) {
        return this.fetch(`${this.base}lists/${id}/events`, {headers: this.#authorization(), signal, cache: "no-store"});
    }

    #authorization() {
        const token = this.getToken();
        return token ? {Authorization: `Bearer ${token}`} : {};
    }

    async #syncOnce(id) {
        for (let attempt = 1; ; attempt++) {
            const list = this.store.get(id);
            if (!list || list.gone) return;

            try {
                const sent = Store.request(list);
                const answer = list.shared
                    ? await this.#request("POST", `lists/${id}/sync`, sent)
                    : await this.#request("PUT", `lists/${id}`, sent);
                this.store.applyResponse(id, sent, answer);
                return;
            } catch (error) {
                if (error.code === "LIST_NOT_FOUND") {
                    this.store.update(id, (it) => {
                        it.gone = true;
                    });
                    return;
                }
                if (attempt >= MAX_ATTEMPTS) throw error;

                if (error.code === "CLOCK_AHEAD") {
                    this.store.restampFutureWrites();
                } else if (error.code === "RESYNC_REQUIRED") {
                    this.store.applyResync(id, await this.#request("POST", `lists/${id}/sync`, {}));
                } else if (error.code === "BUSY") {
                    await new Promise((resolve) => setTimeout(resolve, 200 * 2 ** attempt * Math.random()));
                } else {
                    throw error;
                }
            }
        }
    }

    /**
     * Gets the code people can tell each other to join a list. Only the server can make one, so a list it does
     * not have yet is sent first.
     *
     * @returns {Promise<{code: string, expiresAt: number}>}
     */
    async getShareCode(id) {
        if (!this.store.get(id)?.shared) await this.sync(id);
        return this.#request("POST", `lists/${id}/share-code`);
    }

    /** Joins the list a share code stands for, and returns the list's id. */
    async joinByCode(code) {
        const {listId} = await this.#request("GET", `share-codes/${code}`);
        await this.join(listId);
        return listId;
    }

    /** Fetches a list another device shared. */
    async join(id) {
        const existing = this.store.get(id);
        if (existing && !existing.gone) return;
        this.store.addFetched(id, await this.#request("POST", `lists/${id}/sync`, {}));
    }

    /** Deletes a list for everyone. */
    async deleteForEveryone(id) {
        try {
            await this.#request("DELETE", `lists/${id}`);
        } catch (error) {
            if (error.code !== "LIST_NOT_FOUND") throw error;
        }
        this.store.remove(id);
    }

    async #request(method, path, body) {
        const headers = this.#authorization();
        if (body) headers["Content-Type"] = "application/json";

        const before = this.store.now();
        let response;
        let answer;
        try {
            response = await this.fetch(this.base + path, {method, headers, body: body && JSON.stringify(body)});
            answer = await response.text();
        } catch {
            throw new SyncError("UNREACHABLE", "The server cannot be reached");
        }
        const after = this.store.now();

        if (response.status === 401) throw new SyncError("UNAUTHORIZED", "The server did not accept the access token");
        if (response.status === 204) return null;

        let json;
        try {
            json = JSON.parse(answer);
        } catch {
            throw new SyncError("UNEXPECTED", `The server answered with status ${response.status}`);
        }
        if (json.serverTime) this.store.setServerTime(json.serverTime, (before + after) / 2);
        if (!response.ok) throw new SyncError(json.error ?? "UNEXPECTED", json.message ?? `Status ${response.status}`);
        return json;
    }
}
