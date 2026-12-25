# Shopping-list sync: evaluation of the current approach and alternatives

Written 2026-11-16.

Evaluated: PocketSync `main` (`8f94612`) and `feature/add-item-ids` (`fed521a`).
The data model is taken from PocketPlan `master` (`cf2511cb`). The client side of sync exists only on
PocketPlan `pocket-sync-integration` (`7ec7c306`) and `storage-and-compose-migration` (`ab40502f`).

## 1. Verdict

**The current approach does not give conflict-free sync, and as it stands it loses data when two
devices use a list at the same time.**

- What runs today (API v1 plus the client on `pocket-sync-integration`) is an online-only remote
  CRUD interface. The CRDT code (`CrdtField`, `HybridLogicalClock`, `merge()`, the v2 DTOs) is not
  reachable from any route.
- The v1 write path finds items by comparing their values and uses several separate database steps
  per request. Run against a real MongoDB it deleted items nobody asked to delete, rejected edits
  that did not conflict, and dropped adds it had acknowledged (section 4.2).
- The CRDT pieces would not converge if they were wired in as they are: ties are broken randomly,
  items have no identity, deletions cannot be represented, and lists and categories are overwritten
  instead of merged (section 4.3).

The idea behind v2 is sound, though: one last-writer-wins value per item field, ordered by a hybrid
logical clock. It fits PocketPlan's shopping model well, because item order is derived by sorting
and categories are a fixed set, so the hard CRDT problems (ordered sequences, moves in a tree) do
not arise. I recommend finishing that design (Approach A in section 5) instead of replacing it. If
depending on device clocks is unwanted, Approach C is the smallest design that is correct.

## 2. How this was checked

- Read the server code on both branches and the PocketPlan shopping code on the three branches
  named above.
- Built `main` unchanged in a scratch copy (JDK 17; CI uses 21), ran it against MongoDB 7 in a
  local container and drove it with `curl`. Results are in section 4.2, raw output in the appendix.
- Added six probe tests to the scratch copy that call the existing `HybridLogicalClock`,
  `CrdtField` and `merge()` and print what they do (section 4.3).
- The Android client was not run. Statements about it come from reading `pocket-sync-integration`
  and are marked "by reading".

Nothing in either repository was changed apart from adding this file.

## 3. PocketPlan's shopping model and what sync has to preserve

The model on PocketPlan `master` (`data/shoppinglist/`):

| Level | Type | Identified by | Notes |
|---|---|---|---|
| All lists | `ShoppingListWrapper : ArrayList<Pair<String, ShoppingList>>` | list name (trimmed, unique ignoring case) | Position in the array is the tab order. |
| One list | `ShoppingList : ArrayList<Pair<String, ArrayList<ShoppingItem>>>` | — | One pair per category. |
| Category | `Pair<categoryCode, items>` | one of 17 fixed codes (`So`, `Ob`, `Gt`, …) | Exists only while it has items. Unknown codes are folded into `So` on load (`normalizeCategoryTags()`). |
| Marker | first `ShoppingItem` of each category, `name == null` | — | `checked` holds "category expanded", `amount` holds the category's position. |
| Item | `ShoppingItem(name, tag, suggestedUnit, amount: String?, unit, checked)` | nothing; addressed by position in its category | Shown sorted by (`checked`, `name`). |

What follows from this for sync:

- **Items have no identity.** Two rows `Milk 1 x` are legal and distinct, and nothing but their
  position tells them apart.
- **Editing is remove + add.** The edit dialog removes the old object and adds a new one with
  `checked = false`.
- **Category is a property of the item** (`tag`). The nested category lists are a grouping of the
  items, not independent data.
- **Order inside a category is derived** by sorting, so no ordered-sequence CRDT is needed.
- **View state lives in the model.** Expansion state and category order sit in the marker item.
- **A list is identified by its name**, so renaming changes its identity.
- **`amount` is a string** (up to four characters, may be empty). The server models it as `Float?`,
  which cannot represent the empty string.

What a merge has to do for each thing a user can do:

| User action | Required outcome when two devices act independently |
|---|---|
| Add item | Both additions survive. Two adds of "Milk" are two items. |
| Check / uncheck | Changes that item's flag only; other fields are untouched. |
| Edit name, amount or unit | Per field. Edits to different fields of one item both survive. |
| Change category | A field change on the same item, not a delete plus an insert. |
| Delete, undo delete | Removes exactly that item; undo brings the same item back. |
| Uncheck all, remove checked, clear list, check a whole category | Applies to the items that device had seen. Items added elsewhere at the same time survive. |
| Reorder categories | One order per list (or keep it per device). |
| Expand / collapse category | Stays on the device; not synced. |
| Rename or delete list | The name is a field of a list that has a stable id. |

## 4. Evaluation of the current approach

Paths below are relative to `src/main/kotlin/com/rayleaf/pocketsync/`.

### 4.1 What exists today

| Piece | State |
|---|---|
| API v1 (`adapters/api/v1`) | The only routed API (`adapters/api/Routing.kt:34`) and the one the client uses. Its DTOs carry no ids and no clocks. Every field is stamped with the server's `System.currentTimeMillis()` on arrival (`adapters/api/v1/mapper/ShoppingItemMapper.kt:18`), and an update replaces the whole item. |
| API v2 (`adapters/api/v2`) | DTOs and mappers with clocks, but no route. |
| `core/util/MergeUtil.kt` | `merge()` is never called. |
| `core/SyncServiceImpl.kt` | Plain create, read, update, delete. No merging. |
| `feature/add-item-ids` | Adds item ids generated by the server (`ObjectId()`), switches update and delete to ids, and removes most of v2 (only the clock and field DTOs remain). |
| Tests | None for sync. `./gradlew test` fails on a clean checkout (`ApplicationTest` → `EnvVarError: DB_URL is not set`) and CI runs with `-x test`. |

So "last request to reach the server wins, per whole item" is the effective rule. Client clocks are
never used.

### 4.2 Observed behaviour of the running server (`main`)

| # | Scenario | Result | Cause |
|---|---|---|---|
| S2 | List holds two identical `Milk 1 x` and one `Yogurt`. Delete one Milk. | `204`; **both** Milk rows are gone. | `$pull` matches by value (`adapters/shoppingrepository/ShoppingRepositoryImpl.kt:167`). |
| S6 | Two identical `Eggs 6 x`. Check one. | `200`; **both** are checked. | `arrayFilters` match by value (`…RepositoryImpl.kt:212`). |
| S3 | `Butter 1 x`, unchecked. Device A checks it. Device B has not seen that and changes the amount to 2. | A: `200`. B: `404`; **B's edit is discarded** although it touched a different field. | The old values are the lookup key, so any change by someone else makes the item "not found". |
| S3b | Device B then deletes Butter using its stale copy. | `404`; the item stays. | Same. |
| S4 | Add an item to a well-formed list id that does not exist. | `201 Created`; nothing is stored. | `updateOne` result is not checked (`…RepositoryImpl.kt:68`). |
| S7 | 20 parallel adds into a category the list does not have yet. | All `201`. The list now has **three categories named `Ob`**; all 20 items sit in the first. | "Does the category exist?" and "create it" are separate steps (`…RepositoryImpl.kt:54-66`). |
| S7b | On that list, delete one of the 20 items. | `404`, and **all three `Ob` categories with all 20 items are gone**. | Empty-category cleanup pulls every category with that name (`core/SyncServiceImpl.kt:68-70`, `…RepositoryImpl.kt:185`). |
| S8 | 150 rounds: one request deletes the last item of a category while another adds an item to it. | All 150 adds answered `201`; **6 of the added items were missing afterwards**. | Delete, re-read and category cleanup are three steps; an add that lands in between is removed with the category. |
| S5 | Create a second list with a name that is already taken. | `400`. | List names are unique across the whole server (`core/SyncServiceImpl.kt:25`). |
| S5 | `GET /shopping-lists?name=…` with no credentials, different letter case. | Returns the list with its contents. | No route is behind authentication; lookup by name is open. |
| S5 | `HEAD /shopping-lists/some-unknown-name` | `500`. | `ObjectId(name)` throws outside the handled exception types. |
| S9 | Read the stored item after A's update. | All five fields carry the same server timestamp, counter `0`. | Whole-item replace with fresh stamps. |

`feature/add-item-ids` was not run. By reading, its id-based update and delete remove S2, S6 and
S3b. S3 changes from a rejected edit to a silent overwrite: B's whole-item update resets `checked`.
S4, S7, S7b and S8 are unchanged, because category handling is the same.

Also by reading: the existence check in `core/SyncServiceImpl.kt:83` is inverted (it throws "not
found" when the item *is* found) and can never match anyway, because it compares clocks that were
just created. `getShoppingList` and `deleteShoppingItem` load every list on the server to find one.

### 4.3 Would the CRDT pieces work if they were wired in?

One thing does work. `merge()` on two `ShoppingItem`s whose timestamps differ picks the newer value
per field and gives the same result in both directions (probe P3: name from one device, `checked`
from the other).

The rest does not:

| Problem | Evidence |
|---|---|
| **Ties are broken randomly.** `HybridLogicalClock.compareTo` returns a random `-1` or `1` for equal clocks (`core/model/HybridLogicalClock.kt:35`). | P1: `a.compareTo(a)` returned `-1` 468 times and `1` 532 times. P2: two replicas merging the same two equal-stamp writes ended with different values in 478 of 1000 runs. That is permanent divergence. |
| **It is not a hybrid logical clock.** `now()` is wall-clock milliseconds with counter `0`. There is no device id, the counter is never incremented, and nothing advances the clock when newer remote data is seen. | P5; `HybridLogicalClock.kt:46`. Two devices writing in the same millisecond always tie. |
| **The server supplies missing clocks.** `CrdtField` and `CrdtFieldDto` default to `now()`. | `core/model/CrdtField.kt:14`. A client that omits a clock silently gets server time. |
| **Items have no identity.** A merge cannot tell which item on one device corresponds to which on the other. | P6. `feature/add-item-ids` adds ids, but the server creates them, so an item cannot be created offline. |
| **Lists and categories are overwritten, not merged.** For any property that is not a `CrdtField`, `merge()` returns the second argument (`core/util/MergeUtil.kt:37-39`). | P4: device A added Butter, device B added Cheese. `merge(a,b)` = Milk, Cheese; `merge(b,a)` = Milk, Butter. One addition is always lost, and which one depends on argument order. |
| **Deletions cannot be represented.** There is no deletion marker, so a merged state cannot distinguish "deleted on the other device" from "not yet seen on this device". | Model: `core/model/ShoppingItem.kt`. |
| **Category is the item's position in the document.** Changing category means removing from one array and inserting into another. | Model: `ShoppingList.content[].items[]`. |
| **List and category names are plain strings.** | Model: `ShoppingList.name`, `ShoppingCategory.name`. |

### 4.4 The client on `pocket-sync-integration` (by reading)

- **Online only.** A synced list is locked until a `HEAD` request succeeds; with no connection it is
  read-only. Adds and check toggles are applied locally only after the server confirms.
- **Pull overwrites.** `ShoppingList.merge()` replaces the local content of every category with the
  server's.
- **Only three actions reach the server:** add item, toggle one item, swipe-delete one item. Editing
  an item removes it locally and adds a new one on the server without deleting the old one, so the
  old version returns on the next refresh. Uncheck all, remove checked, clear list, check a whole
  category, undo delete, category reorder, rename and delete list stay local and are reverted by
  the next refresh.
- **A second device cannot join a list.** Sync is only ever enabled by uploading a new list;
  `getShoppingLists(name)` is declared but never called. At present there is nothing to sync between.
- **"Enable sync" sends the first category code as the list name** (`ShoppingList.kt:69`). Because
  names are unique server-wide, the second list that starts with the same category gets `400`.
- **`amount?.toFloat()` throws** on an empty amount (`ShoppingList.kt:61`), which the add dialog allows.
- **Sync id and lock are stored as fake items in a `meta` category.** PocketPlan `master` now folds
  unknown categories into `So` on load, which would turn that metadata into visible shopping items.
- `storage-and-compose-migration` adds an `id` to `ShoppingItem` and id-based endpoints, but no
  server call is wired at its tip. Its Room entities identify a list by its name and an item by
  (`id`, `templateId`, `listName`), so there is still no stable list id to sync on.

### 4.5 Sharing and access

This is separate from merge semantics, but it blocks multi-user use. There is no notion of a user.
`plugins/Security.kt` is the Ktor sample and protects none of the API routes. List names share one
global namespace and can be looked up by anyone. `ObjectId`s contain a timestamp and a counter, so
they are not suitable as a secret share handle. PocketPlan's `privacy.txt` currently states that
there is no server and no internet use.

### 4.6 Worth keeping

- Per-field last-writer-wins, and the clock concept as such.
- `CrdtField`, the clock DTOs and their mappers.
- The ports-and-adapters layout: the merge logic can sit in `core` with no database knowledge.
- The fixed set of category codes.

## 5. Approaches

Terms used below. A *tombstone* is a marker that an item was deleted, kept so that other devices
learn about the deletion. *Last-writer-wins (LWW)* keeps, of two values for the same field, the one
with the greater timestamp. A *hybrid logical clock (HLC)* is a timestamp made of wall-clock time, a
counter and a device id; a device always stamps later than anything it has already seen, even when
its wall clock is behind.

### A. Finish the field-level LWW design (recommended)

Every device holds the full state of a list and can change it offline. Syncing means exchanging
state with the server and merging. The merge is the same function everywhere, and it gives the same
result in any order and any number of times, so retries and odd interleavings are harmless.

```kotlin
data class Hlc(val wallMillis: Long, val counter: Int, val nodeId: String)  // compared in this order
data class Lww<T>(val value: T, val at: Hlc)                                // merge: keep the greater `at`

data class SyncItem(
    val id: String,                    // UUID created on the device that adds the item
    val name: Lww<String>,
    val category: Lww<String>,         // PocketPlan's `tag`
    val suggestedUnit: Lww<String?>,
    val amount: Lww<String?>,          // keep PocketPlan's string
    val unit: Lww<String?>,
    val checked: Lww<Boolean>,
    val deleted: Lww<Boolean>,         // tombstone
)

data class SyncList(
    val id: String,                    // random UUID; also the handle used to share the list
    val name: Lww<String>,
    val categoryOrder: Lww<List<String>>,  // optional
    val items: Map<String, SyncItem>,      // flat, keyed by item id
)
```

Merging two `SyncList`s: take the union of item ids; for an id present on both sides, merge field by
field with LWW; merge `name` and `categoryOrder` with LWW.

How PocketPlan's actions map onto it:

| Action | Writes |
|---|---|
| Add | New `SyncItem` with a new UUID. |
| Edit | A new stamp **only on the fields whose value changed**, on the same id. This replaces today's remove + add. |
| Check / uncheck | `checked`. |
| Change category | `category`. |
| Delete / undo | `deleted = true` / `deleted = false` with a newer stamp. |
| Bulk actions | The same single-item writes, for each item currently visible on that device. |
| Category lists, marker items, expansion state | Rebuilt on the device from the visible items. Not part of the synced state. |

With this, S2 and S6 affect one item and S3 keeps both edits. S7 and S8 disappear because categories
are no longer stored and each sync is a single versioned write (see "Server storage" below).

Decisions to make explicit:

- **Delete against a concurrent edit.** With the model above the delete wins, because an edit does
  not touch `deleted`. That is the simple choice and reasonable for a shopping list.
- **Clock rules.** On a local write: `wall = max(lastWall, now)`; if `wall` did not advance,
  `counter + 1`, otherwise `0`. After merging remote data, advance the local clock past the greatest
  stamp seen. The server returns its own time on every sync so devices can correct for a wrong
  clock, and it refuses stamps more than a few minutes ahead of its time, so a device set to next
  year cannot win every future conflict.
- **Node id.** Random per installation. It must be regenerated when a PocketPlan backup is
  imported, otherwise two devices restored from one backup would issue identical stamps. As a
  safeguard, break a full tie on the value so the merge stays deterministic.
- **Unknown category codes.** PocketPlan rewrites them to `So` on load. In a synced list that
  rewrite must stay display-only, or an older app version would overwrite a category it does not
  know.

Protocol: one call does push and pull.
`POST /api/v2/lists/{id}/sync` with `{ since, items, name?, categoryOrder? }` returns
`{ cursor, items changed after since, name, categoryOrder, serverTime }`. Sending the same request
twice changes nothing. A "list changed, sync now" hint can be
added later (see [Live changes](#live-changes-server-sent-events-or-websockets)); correctness does not
depend on it.

Server storage: one MongoDB document per list, `items` as an object keyed by item id, plus a
`version` number. A sync reads the document, merges in Kotlin, and writes it back only if `version`
is unchanged, retrying otherwise. This is a single-document operation, so it needs no transactions
(and therefore no replica set). The version at which an item last changed doubles as the `since`
cursor.

Tombstones: shopping lists churn, so they accumulate. The server can drop tombstones older than a
retention period (for example 90 days). A device that has not synced for longer does a full resync
and keeps only those local items it created after its last successful sync.

Client: `ShoppingItem` needs an `id` (already present on `storage-and-compose-migration`). Stamps,
tombstones, node id, clock state and cursor belong in a separate store keyed by item id, not in a
`meta` category; the unused `StorageId.SHOPPING_SYNC` slot is the natural place. Local changes are
applied immediately and synced when a connection exists, so the lock goes away. A join-by-id flow
is needed.

Limits: when two devices change the same field of the same item without having synced in between,
one value is dropped without notice. Wall clocks decide only that case. Additive edits ("one more")
do not add up, which PocketPlan does not offer anyway.

### B. Server-ordered mutation log with client rebase

Each user action becomes a small record (`addItem`, `setField`, `deleteItem`, …) with an id made of
client id and a counter. The device applies it locally and queues it. The server applies mutations
in the order they arrive, remembers the last mutation id per client so a retry is not applied twice,
and treats a mutation on a missing item as a no-op. On pull the device takes the server's state and
re-applies its still-queued mutations on top. Replicache popularised this model.

- For: no dependence on device clocks; no timestamps per field; mutations can carry intent, for
  example "uncheck everything, including items I have not seen".
- Against: the most client work of all options (queue, two copies of state, rebase). The order is
  arrival order, not edit order: an uncheck made offline on Monday and synced on Thursday overrides
  a check made on Wednesday. Item ids and an atomic per-list write on the server are needed just as
  in A.

### C. Snapshot three-way merge with a version check

Items have ids. The server stores each list as one blob with a version number. A device keeps the
last state it received (the *base*) next to its working copy. To sync it fetches the server state,
merges per item and field (changed on one side → take that side; changed on both → a fixed rule
such as "the device syncing now wins"; in the base but missing on one side → deleted there; not in
the base → added), and writes the result back on condition that the version has not changed. If it
has, it repeats.

- For: the smallest correct design. No clocks and no tombstones, because the base tells a deletion
  from an addition. The server never interprets the content, which makes end-to-end encryption
  possible.
- Against: same arrival-order rule as B. The whole list is transferred on each sync (fine at this
  size). The merge rules live only in the app, so all app versions must agree on them. A device that
  loses its base, for example after a reinstall, has to accept the server state or risk duplicates.

A's merge function can also be run on devices only, with the server reduced to C's versioned store.
That combines A's merge with the option of end-to-end encryption.

### D. An existing CRDT library, with the server as relay

Model the list as a document of a CRDT library and let the server store and forward its binary
updates. The realistic candidate for Kotlin on Android is Automerge: `org.automerge:automerge`
(0.0.7 at the time of writing), a wrapper around the Rust core, with a separate
`org.automerge:androidnative` artifact carrying the native libraries. The Kotlin binding for Yjs's Rust port (`y-crdt/ykt`) shows
no activity since January 2023, and I found no published Kotlin or Android package for Loro, only
its UniFFI layer (`loro-ffi`).

- For: a tested merge implementation and richer types (counters, text) if they are ever needed.
- Against: a native dependency with 0.0.x version numbers in an app distributed through F-Droid and
  Play; a document format that is opaque to the server and to debugging; as far as I know Automerge
  keeps the full edit history, which keeps growing for a list that turns over weekly. What these
  libraries are best at, ordered sequences and text, is not needed here.

### E. Considered and not recommended

- **CouchDB-style replication** (the history shows an earlier Couchbase attempt). Replication there
  detects conflicting revisions per document and picks a winner; it does not merge fields. With one
  document per item and a custom resolver you would rebuild A's merge on top of a heavier stack.
- **Hosted sync services.** They conflict with self-hosting (the app has a server-URL setting) and
  with the app's privacy statement, and proprietary SDKs are a problem for F-Droid.

### Comparison

| | A: field LWW + HLC | B: mutation log | C: three-way merge | D: CRDT library |
|---|---|---|---|---|
| Works offline | yes | yes | yes | yes |
| Same-field conflict decided by | edit time (HLC) | arrival at server | arrival at server | library rule |
| Depends on device clocks | only for same-field conflicts; bounded by the server | no | no | no |
| Needs tombstones | yes, with retention | no, if pulls return the full list | no | internal |
| Server work | merge + versioned write | apply mutations in order | versioned blob store | blob relay |
| Client work | medium | high | medium | medium, plus native library |
| Reuses existing code | `CrdtField`, clock DTOs, mappers | little | little | none |
| End-to-end encryption possible | only if merging moves to the devices | no | yes | yes |

## 6. Recommendation and order of work

Take Approach A. It gives the outcomes listed in section 3, it is what the code base is already
heading towards, and the amount of new machinery is modest because the model needs neither ordered
sequences nor moves. Choose C instead if "the device that syncs later wins" is acceptable and you
would like to avoid clocks and tombstones altogether.

Suggested order:

1. **Identity and sharing.** Client-generated UUIDs for lists and items; an unguessable list id as
   the share handle; remove lookup by name and the global name uniqueness; decide on authentication.
2. **Core.** `Hlc` with node id and a deterministic total order; `Lww`; explicit merge functions for
   item and list in place of the reflective `merge()`. Add property tests for the three laws the
   merge must satisfy: `merge(a,b) == merge(b,a)`, `merge(a,merge(b,c)) == merge(merge(a,b),c)`,
   `merge(a,a) == a`.
3. **Server.** Flat per-list document with a version check; the v2 sync endpoint; reject stamps too
   far ahead; never stamp client data on the server. Retire the by-value v1 endpoints.
4. **Client.** Item ids, the separate sync store, stamping on write, in-place edits, merge on pull
   instead of overwrite, a join flow, no lock.
5. **Tombstone retention** and the full-resync path.
6. **Optional:** change hints; category order as a synced field.

## Live changes: server-sent events or WebSockets

To show a change on other devices at once, the server has to reach a device without being asked. Both
server-sent events (SSE) and WebSockets can do that.

What has to be sent is small. A device's own changes already have a way to the server: `POST …/sync`
merges, may be repeated and reports conflicts and clock errors. What is missing is the other direction, and
there one message is enough: "the list is at version 7 now". The device then syncs as always.

| | SSE | WebSockets |
|---|---|---|
| Direction | Server to device, which is the missing one | Both; the second would be unused, or duplicate `sync` with its own framing, retries and error codes |
| Access token | The same `Authorization` header and the same check as every request | Browsers cannot set headers for a WebSocket, so the token would have to go into the address, where it is logged, or into a first message with a check of its own |
| PocketPlan | An ordinary `GET` read line by line; works with the `HttpURLConnection` it uses | Needs a WebSocket library |
| Proxies | Ordinary HTTP; buffering must be off, which a header does for nginx | The connection upgrade has to be configured |
| Errors | HTTP status codes, so an unknown list is a `404` | Close codes, after the connection was accepted |
| Connections per browser | At most 6 per server over HTTP/1.1, no practical limit over HTTP/2 | A separate, much higher limit |
| Delay of a change | One request more than a pushed change, because the device fetches it | The same with hints; one request less if the change itself is pushed |

**Decision: SSE.** It adds the missing direction and leaves everything else as it is. The connection limit
is its one real drawback; the web UI therefore only listens while its page is visible.

The events carry the version and not the change, although SSE could transport it. This way there is one
path by which state reaches a device, and a lost, repeated or late event cannot make it wrong.

WebSockets would be the better choice for something that is sent often in both directions and not worth
keeping, such as showing who is typing. If that is wanted one day, it can be added next to the events.

**Limit:** the events are passed on within one server process. Several instances sharing a database would
need MongoDB change streams, which require a replica set, or a message broker behind the `ListEvents` port.
Until then, devices on another instance see a change with their next regular sync.

## Appendix: raw output

Server scenario against `main` (HTTP status, then what was sent):

```
== S2 identical items are legal in PocketPlan; deleting one deletes all
before: [{"cat":"Km","items":["Milk 1.0 [ ]","Milk 1.0 [ ]","Yogurt 1.0 [ ]"]}]
204 <- delete ONE Milk
after:  [{"cat":"Km","items":["Yogurt 1.0 [ ]"]}]

== S3 two devices edit different fields of the same item
201 <- add Butter 1 [ ]
200 <- device A: check Butter
404 <- device B (has not seen A's change): amount 1 -> 2
result: [{"cat":"Km","items":["Yogurt 1.0 [ ]","Butter 1.0 [x]"]}]

== S3b device B deletes an item device A just edited
404 <- device B (stale view): delete Butter 1 [ ]

== S4 add item to a list id that does not exist
201 <- POST item to unknown list
404 <- GET that list

== S5 list names are global; lookups need no credentials
400 <- second 'user' creates a list with the same name
anonymous GET ?name= (different case): [{"id":"6afb5243981983373ca289c9","name":"Groceries-254740","items":2}]
500 <- HEAD with a name that is neither a known name nor an ObjectId

== S6 update when identical items exist
200 <- check ONE Eggs
result: [{"cat":"Km","items":["Eggs 6.0 [x]","Eggs 6.0 [x]"]}]

== S7 race: 20 parallel adds into a category that does not exist yet
  responses:      20 201
{"categories_named_Ob":3,"items_per_category":[20,0,0],"total_items":20}

== S7b follow-up on the list with 3 duplicate 'Ob' categories
before: {"cats":["Ob","Ob","Ob"],"items":20}
404 <- delete ONE item (Fruit1)
after:  {"cats":[],"items":0}

== S8 race: delete the last item of a category while another device adds to it
adds acknowledged with 201: 150 / 150; acknowledged adds missing afterwards: 6

== S9 stored item "Butter" after device A's update (server time at read: 1794855514569)
name, suggestedUnit, amount, unit, checked: each { physicalTime: 1794855491745, logicalCounter: 0 }
```

Probe tests against the existing classes:

```
[P1] a == b: true; a.compareTo(b) over 1000 calls: {1=478, -1=522}; a.compareTo(a): {-1=468, 1=532}
[P2] two replicas merging the same two equal-timestamp writes ended with different values in 478 / 1000 runs
[P3] merge(a,b): name=Apples checked=true; merge(b,a): name=Apples checked=true; commutative=true
[P4] category merge(a,b) items=[Milk, Cheese]; merge(b,a) items=[Milk, Butter]; commutative=false
[P4] list merge(a,b) name=Party cats=[[Milk, Cheese]]; merge(b,a) name=Weekend cats=[[Milk, Butter]]
[P5] v1 DTO has no clock; every field stamped server-side within [1794855550814, 1794855550815]: true; logical counters=[0, 0, 0, 0, 0]
[P6] same logical item on two devices, only amount differs: equal=false; ShoppingItem has an id field: false
```
