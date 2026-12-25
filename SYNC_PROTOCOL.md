# Shopping-list sync protocol (API v2)

This describes what a client has to do to sync a shopping list through PocketSync. It implements
Approach A of [SYNC_EVALUATION.md](SYNC_EVALUATION.md). The request and response schemas are also in
`src/main/resources/openapi/documentation.yaml`, served by the running server at `/swagger`.

Every device keeps the whole list and changes it locally, online or not. A sync sends the server what
the device changed and brings back what the device has not seen. The server and every device combine
states with the same merge (section 2), so all of them end up with the same list whatever order the
syncs happen in.

## 1. Ids

| Id | Created by | Form |
|---|---|---|
| List id | The device that shares the list | A random UUID in lowercase, for example `6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11`. It is the only thing needed to read and change the list, so it must come from a secure random source (`UUID.randomUUID()` does). People exchange a link containing it or a share code (section 11), never the bare id. |
| Item id | The device that adds the item | A random UUID in lowercase. It never changes, also not when the item is edited or moved to another category. |
| Node id | Each installation, once | 1 to 64 characters of `A-Z a-z 0-9 _ -`; a UUID fits. It must be created anew when a backup is restored onto a device, so that two devices never share one. |

## 2. State and merge

A list is a name, an optional category order, and a set of items. Every value is stored together with
the timestamp of the write that set it:

```json
{"value": "Milk", "hlc": {"physicalTime": 1794855491745, "logicalCounter": 0, "nodeId": "a1b2c3"}}
```

An item has seven such fields:

| Field | Value | Notes |
|---|---|---|
| `name` | string | At most 200 characters. |
| `category` | string | PocketPlan's `tag`. Not blank, at most 32 characters. The server does not check it against a fixed set. |
| `suggestedUnit`, `amount`, `unit` | string or `null` | At most 32 characters. `amount` stays a string, as in PocketPlan. |
| `checked` | boolean | |
| `deleted` | boolean | `true` once the item was deleted. A deleted item stays in the state so that other devices learn of the deletion. |

Merging two states:

- **Items:** take every item id that either side has. An item both sides have is merged field by field.
- **A field** (also the list's `name` and `categoryOrder`): keep the one with the greater timestamp.
- **Timestamps** compare by `physicalTime`, then `logicalCounter`, then `nodeId` (as plain ASCII strings).
- **Identical timestamps with different values** can only occur if two installations share a node id.
  The greater value then wins, with `null` before any string, `false` before `true`, strings by UTF-16
  code unit and lists element by element.

Consequences worth knowing: edits to different fields of one item both survive; if two devices change
the same field, the later write wins and the other is dropped; a delete wins over an edit made
elsewhere at the same time, because the edit does not touch `deleted`.

Category lists, marker items, expansion state and item order are not part of the synced state. A device
derives them from the items it can see. A category code the app does not know must be left as it is in
the synced state and only be mapped to a known one for display.

## 3. Writing on a device

A device keeps, per list: the state, its cursor (section 5), and which items changed since the last
sync. It also keeps one clock for the installation: the last `physicalTime` and `logicalCounter` it used.

**Making a timestamp** for a local write:

1. Take the current time in milliseconds, corrected by the offset to the server's time if one is known
   (section 6).
2. If it is greater than the last `physicalTime` used, use it with `logicalCounter` 0.
3. Otherwise keep the last `physicalTime` and add 1 to `logicalCounter`.

**After every sync**, look at all timestamps the server returned. If the greatest of them is later than
the device's last one, continue from it. A device therefore always stamps later than anything it has
seen, even if its wall clock is behind.

**What each action writes:**

| Action | Writes |
|---|---|
| Add an item | A new item with a new id; every field gets a timestamp. |
| Edit an item | A new timestamp on the fields whose value changed, and only on those. The item keeps its id. |
| Check, uncheck | `checked`. |
| Change category | `category`. |
| Delete, undo delete | `deleted = true`, `deleted = false`. |
| Uncheck all, remove checked, clear list, check a category | The same single-item writes for each item the device can see. |
| Rename the list, reorder categories | The list's `name`, `categoryOrder`. |

## 4. Endpoints

All bodies are JSON. If the server was started with `API_TOKEN`, every request needs the header
`Authorization: Bearer <token>`; otherwise it answers `401`.

| Request | Purpose | Answers |
|---|---|---|
| `PUT /api/v2/lists/{id}` | Share a list. Body: `name` (required), `categoryOrder`, `items`. | `201` if the list is new, `200` if it existed and the body was merged into it. |
| `POST /api/v2/lists/{id}/sync` | Sync. Body: `since`, `name`, `categoryOrder`, `items`, all optional. | `200` |
| `DELETE /api/v2/lists/{id}` | Delete the list for every device. | `204` |
| `GET /api/v2/lists/{id}/events` | Be told when to sync (section 10). | `200`, a stream that stays open |
| `POST /api/v2/lists/{id}/share-code` | Get a code people can tell each other (section 11). No body. | `200` |
| `GET /api/v2/share-codes/{code}` | Find the list a share code stands for (section 11). | `200` |

`PUT` and `sync` answer with the same body:

```json
{
  "cursor": 7,
  "serverTime": 1794855514569,
  "name": {"value": "Groceries", "hlc": {"physicalTime": 1794855000000, "logicalCounter": 0, "nodeId": "a1b2c3"}},
  "items": [
    {
      "id": "0d0d6c1e-7a57-4f6e-9b1a-3c2f5e8a9b01",
      "name": {"value": "Milk", "hlc": {"physicalTime": 1794855491745, "logicalCounter": 0, "nodeId": "a1b2c3"}},
      "category": {"value": "Km", "hlc": {"physicalTime": 1794855491745, "logicalCounter": 1, "nodeId": "a1b2c3"}},
      "suggestedUnit": {"value": null, "hlc": {"physicalTime": 1794855491745, "logicalCounter": 2, "nodeId": "a1b2c3"}},
      "amount": {"value": "1", "hlc": {"physicalTime": 1794855491745, "logicalCounter": 3, "nodeId": "a1b2c3"}},
      "unit": {"value": "l", "hlc": {"physicalTime": 1794855491745, "logicalCounter": 4, "nodeId": "a1b2c3"}},
      "checked": {"value": true, "hlc": {"physicalTime": 1794855502113, "logicalCounter": 0, "nodeId": "d4e5f6"}},
      "deleted": {"value": false, "hlc": {"physicalTime": 1794855491745, "logicalCounter": 6, "nodeId": "a1b2c3"}}
    }
  ]
}
```

- `items` holds the items that changed on the server after `since`, deleted ones included, each with all
  of its fields. Without `since` it holds every item. An item the server now holds exactly as the device
  just sent it is left out.
- `name` is always present. `categoryOrder` is left out until a device has set one.
- An item in a request always carries all seven fields. A request may leave out a `value` that is
  `null`; the server always writes it. Fields the server does not know are ignored.
- A request with no changes still needs a body: send `{}`.

## 5. Syncing

**Sharing a list:** create the list id, then `PUT` the whole list. Store the returned `cursor`.

**Joining a list:** get its id from the link or with the share code (section 11), then `POST …/sync` with `{}`. The answer is the whole list. Store the returned `cursor`.

**Every later sync:**

1. `POST …/sync` with `since` set to the stored cursor, the items changed since the last sync, and
   `name` or `categoryOrder` if they were changed.
2. Merge the returned `name`, `categoryOrder` and `items` into the local state with the merge of
   section 2. Do not replace the local state: the device may have changed it again while the request
   was under way.
3. Store the returned `cursor`, forget which items had changed (apart from those changed again since
   step 1), and advance the clock as described in section 3.

A request that fails or gets no answer can simply be sent again, changed or unchanged. Merging the same
change twice has no effect, and the cursor only moves when an answer arrives.

## 6. Failures

A failed request is answered with a status and this body:

```json
{"error": "CLOCK_AHEAD", "message": "…", "serverTime": 1794855514569}
```

| Status | `error` | Meaning | What the device does |
|---|---|---|---|
| 400 | `INVALID_REQUEST` | Malformed JSON, id, value or timestamp. | Nothing to retry; this is a bug in the client. |
| 401 | (no body) | Missing or wrong access token. | Ask for the token. |
| 404 | `LIST_NOT_FOUND` | The list was never shared or was deleted. | Stop syncing this list. Do not `PUT` it again unless the user asks to share it anew. |
| 404 | `SHARE_CODE_NOT_FOUND` | No list has this share code, or the code expired. | Tell the user to check the code or to ask for a new one. |
| 409 | `RESYNC_REQUIRED` | The cursor cannot be served (section 7). | Resync as described in section 7. |
| 415 | (no body) | The request had no JSON body. | Send `{}`. |
| 422 | `CLOCK_AHEAD` | A timestamp is more than the allowed drift (5 minutes by default) ahead of the server. | Compute the offset between `serverTime` and the device's time, give the writes that were not synced yet new timestamps with the corrected time, and sync again. |
| 429 | `TOO_MANY_ATTEMPTS` | Too many wrong share codes were tried on this server. | Tell the user to try again later. The header `Retry-After` has the seconds to wait. |
| 503 | `BUSY` | Too many requests changed the list at once. | Send the request again. |

In every case nothing of the request was applied.

`serverTime` is in every answer of `PUT` and `sync` as well. A device should keep the offset to its own
time and use it when it makes timestamps, so that a wrong device clock neither loses every conflict nor
gets refused.

## 7. Deleted items and resync

The server drops a deleted item once the deletion has been on the server for the retention period
(90 days by default). A device that has synced in that time has seen the deletion and can drop its own
copy of the deleted item as well.

A device that did not sync in that time gets `409 RESYNC_REQUIRED`, because the server can no longer
tell it which items were deleted. It then:

1. Fetches the whole list: `POST …/sync` with `{}`.
2. Drops every local item that is not in the answer, except the items it added itself and has not
   synced yet.
3. Merges the answer into what is left and stores the returned cursor.
4. Syncs as usual, which sends the changes that survived step 2.

The same answer is given if a cursor is greater than the server's, which happens after the server's
data was restored from a backup.

## 8. Limits

| What | Limit |
|---|---|
| Items in a list, deleted ones within the retention period included | 5000 |
| Items in one request | 5000 |
| List name | Not blank, 50 characters |
| Item name | 200 characters |
| Category code | Not blank, 32 characters |
| `suggestedUnit`, `amount`, `unit` | 32 characters |
| Category order | 200 codes |
| `physicalTime` | Not negative, at most the server's time plus the allowed drift |

## 9. Server configuration

| Environment variable | Default | Meaning |
|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD`, `DB_NAME` | required | The MongoDB to use. Lists are stored in the collection `shopping_lists_v2`, one document per list, and share codes in `share_codes`. |
| `API_TOKEN` | not set | If set, every request to `/api` has to carry it as a bearer token. |
| `MAX_CLOCK_DRIFT_SECONDS` | `300` | How far ahead of the server's time a timestamp may be. |
| `TOMBSTONE_RETENTION_DAYS` | `90` | How long a deleted item is kept after the server learned of the deletion. |

## 10. Live changes

While a list is on the screen, a device can keep `GET /api/v2/lists/{id}/events` open to learn of changes
as they happen. The answer is a stream of
[server-sent events](https://html.spec.whatwg.org/multipage/server-sent-events.html):

```
: heartbeat

event: changed
data: {"cursor":7}

event: deleted
data: {}
```

| Event | Meaning | What the device does |
|---|---|---|
| `changed` | The list is at this cursor now. Sent once right after connecting and then after every change, the device's own included. | Sync as in section 5, unless its stored cursor is the same and it has no changes to send. If a sync is under way, wait for its answer before comparing. |
| `deleted` | The list was deleted. The stream ends. | Sync, which is answered with `404 LIST_NOT_FOUND`. |

- **An event is only a hint.** It never carries the change itself, and several changes in a row may be
  reported as one. A device that misses events, or does not listen at all, is still correct after its next
  sync, so it must keep syncing now and then as well, for example once a minute.
- **Heartbeats:** the server sends a line starting with `:` every 25 seconds. A device that receives nothing
  for 60 seconds should give the connection up, so its read timeout has to be longer than 25 seconds.
- **Reconnecting:** when the stream ends or breaks, connect again after a pause that grows with every failed
  attempt, for example from 1 to 30 seconds. The first `changed` tells whether something was missed. Section
  6 applies if the server answers with an error status.
- **Close the stream** when the list leaves the screen or the app goes to the background.
- The access token is sent in the `Authorization` header as with every request. `EventSource` in browsers
  cannot do that; `fetch` can.

## 11. Share codes

The id of a list is too long to say out loud. A device can therefore ask the server for a share code: eight
digits that stand for the list for 24 hours.

**Sharing:** `PUT` the list if the server does not have it yet, then `POST /api/v2/lists/{id}/share-code`:

```json
{"code": "48291357", "expiresAt": 1794941891745}
```

Show the code in two groups of four digits (`4829 1357`) together with the time it expires. A list has one code
at a time: asking again returns the same code and makes it last for 24 hours again. So ask whenever the user
opens the dialog, and do not store the code. Treat it as text, because it can start with zeros.

**Joining:** remove spaces and hyphens from what the user entered. If eight digits remain, it is a share code:
`GET /api/v2/share-codes/48291357` answers

```json
{"listId": "6f1c2a52-9d0e-4c3b-8a57-0b6f5d1e2c11"}
```

From then on only the id is used, so the device stays connected to the list after the code has expired.
Anything else the user entered may be a link; the id is the UUID in it: `https://<server>/#/join/<id>`. Such a
link works as long as the list exists. A device that already has the list just opens it.

**Why a code expires:** unlike an id, eight digits can be guessed. That is only impractical because few codes
are valid at a time and because the server looks up at most 20 wrong codes per minute, counted for everybody
together and by each server process. Beyond that it answers `429 TOO_MANY_ATTEMPTS`, also to the right code. With
ten codes valid at a time, somebody guessing without a break needs about a year to hit one of them. A server that
can be reached from the internet should have an `API_TOKEN` as well, which keeps strangers from trying at all.
