// Listens to the server's events about one list (SYNC_PROTOCOL.md, section 10).
//
// This reads the stream with fetch() instead of EventSource, because EventSource cannot send the access
// token.

const FIRST_RETRY = 1_000;
const LAST_RETRY = 30_000;

/** The server sends a heartbeat every 25 seconds. Without a sign of life for longer, the connection is dead. */
const SILENCE_LIMIT = 60_000;

/** The parts of a response as they arrive. Not every browser can loop over a ReadableStream itself. */
async function* read(stream) {
    const reader = stream.getReader();
    try {
        for (let part = await reader.read(); !part.done; part = await reader.read()) yield part.value;
    } finally {
        reader.cancel().catch(() => {});
    }
}

/** Splits a stream of server-sent events into {event, data}. `onActivity` is called for heartbeats, too. */
export async function* readEvents(body, onActivity = () => {}) {
    const decoder = new TextDecoder();
    let text = "";
    for await (const chunk of body) {
        onActivity();
        text += decoder.decode(chunk, {stream: true});
        // The end of a line may arrive in two parts, so a "\r" at the end has to wait for the next one.
        const blocks = text.replace(/\r\n/g, "\n").split("\n\n");
        text = blocks.pop();
        for (const block of blocks) {
            const fields = {};
            for (const line of block.split("\n")) {
                const [, field, value] = /^(event|data): ?(.*)$/.exec(line) ?? [];
                if (field) fields[field] = value;
            }
            if (fields.data !== undefined) yield {event: fields.event ?? "message", data: JSON.parse(fields.data)};
        }
    }
}

export class ListWatcher {
    #abort = null;
    #id = null;

    /**
     * @param open Opens the stream of a list: (id, signal) => Promise<Response>.
     * @param onEvent Called with (id, event, data).
     * @param onLive Called with (id, live) when the connection is made or lost.
     */
    constructor({open, onEvent, onLive = () => {}, firstRetry = FIRST_RETRY, silenceLimit = SILENCE_LIMIT}) {
        this.open = open;
        this.onEvent = onEvent;
        this.onLive = onLive;
        this.firstRetry = firstRetry;
        this.silenceLimit = silenceLimit;
        this.live = false;
    }

    /** Watches this list and no other. `null` stops watching. */
    watch(id) {
        if (id === this.#id) return;
        this.#abort?.abort();
        this.#id = id;
        this.#setLive(id, false);
        if (id === null) return;
        this.#abort = new AbortController();
        this.#run(id, this.#abort.signal);
    }

    /** Connects again now, for example because the network is back or the access token was changed. */
    restart() {
        const id = this.#id;
        this.watch(null);
        this.watch(id);
    }

    async #run(id, stopped) {
        let retry = this.firstRetry;
        while (!stopped.aborted) {
            const connection = new AbortController();
            const signal = AbortSignal.any([stopped, connection.signal]);
            let silence;
            const alive = () => {
                clearTimeout(silence);
                silence = setTimeout(() => connection.abort(), this.silenceLimit);
            };

            try {
                alive();
                const response = await this.open(id, signal);
                if (response.ok) {
                    for await (const {event, data} of readEvents(read(response.body), alive)) {
                        if (stopped.aborted) return;
                        retry = this.firstRetry;
                        this.#setLive(id, true);
                        this.onEvent(id, event, data);
                    }
                } else {
                    // Do not keep the connection busy with an answer nobody reads.
                    connection.abort();
                }
            } catch {
                // Tried again below. That the server cannot be reached is reported by the sync.
            } finally {
                clearTimeout(silence);
            }
            if (stopped.aborted) return;

            this.#setLive(id, false);
            // Spread out, so that not everyone returns at the same moment after the server was restarted.
            await pause(retry * (0.5 + Math.random() / 2), stopped);
            retry = Math.min(retry * 2, LAST_RETRY);
        }
    }

    #setLive(id, live) {
        if (this.live === live) return;
        this.live = live;
        this.onLive(id, live);
    }
}

function pause(duration, signal) {
    return new Promise((resolve) => {
        const timer = setTimeout(resolve, duration);
        signal.addEventListener("abort", () => {
            clearTimeout(timer);
            resolve();
        }, {once: true});
    });
}
