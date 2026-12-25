// The user interface. What it shows always comes from the store; a sync only changes the store.

import {CATEGORIES, DEFAULT_CATEGORY, moveCategory, shownCategory, sortCategories, UNITS} from "./categories.js";
import {ListWatcher} from "./events.js";
import {formatShareCode, hasChanges, parseListId, parseShareCode, Store, visibleItems} from "./model.js";
import {SyncClient} from "./sync.js";

const TOKEN_KEY = "pocketsync.token";
/** How often the open list is synced while the server cannot be listened to or a change could not be sent. */
const OPEN_LIST_INTERVAL = 5_000;
const ALL_LISTS_INTERVAL = 60_000;
const TOAST_DURATION = 6_000;

const $ = (selector, root = document) => root.querySelector(selector);

/** Creates an element. Text is always set as text, never as HTML: list contents come from other people. */
function element(tag, properties = {}, ...children) {
    const {data = {}, attributes = {}, ...rest} = properties;
    const node = Object.assign(document.createElement(tag), rest);
    Object.assign(node.dataset, data);
    for (const [name, value] of Object.entries(attributes)) node.setAttribute(name, value);
    node.append(...children);
    return node;
}

const store = new Store(localStorage);
const client = new SyncClient({store, getToken: () => localStorage.getItem(TOKEN_KEY)});

const watcher = new ListWatcher({
    open: (id, signal) => client.openEvents(id, signal),
    onEvent: (id, event, data) => sync(id, event === "changed" ? data.cursor : undefined),
    onLive: () => render(),
});

/** The last sync's error per list id. */
const errors = new Map();
let openId = null;
let suggestions = new Map();

// --- Syncing -----------------------------------------------------------------------------------------

async function sync(id, cursor) {
    try {
        await (cursor === undefined ? client.sync(id) : client.syncTo(id, cursor));
        errors.delete(id);
    } catch (error) {
        errors.set(id, error);
        if (!error.code) console.error(error);
    }
    render();
}

const syncAll = () => Promise.all(store.ids().map((id) => sync(id)));

/**
 * Watches the open list. Not while the page is hidden: a browser allows only six connections to a server
 * over HTTP/1.1, and forgotten tabs would use them up.
 */
function watch() {
    const list = document.hidden || !openId ? null : store.get(openId);
    watcher.watch(list?.shared && !list.gone ? openId : null);
}

/** Shows a change made by the user and sends it. */
function changed(id = openId) {
    render();
    sync(id);
}

const ERROR_TEXTS = {
    UNREACHABLE: "The server cannot be reached",
    UNAUTHORIZED: "The server did not accept the access token",
    LIST_NOT_FOUND: "The server does not have this list. It may have been deleted",
    SHARE_CODE_NOT_FOUND: "There is no list with this code. It may have expired, so ask for a new one",
    TOO_MANY_ATTEMPTS: "Too many wrong codes were tried. Wait a minute and try again",
    BUSY: "The server is busy, try again",
};
const errorText = (error) => ERROR_TEXTS[error.code] ?? `Sync failed: ${error.message}`;

// --- Rendering ---------------------------------------------------------------------------------------

let rendered = "";

/** Between pressing and releasing a button, replacing the elements would swallow the click. */
let pressing = false;

function render() {
    watch();
    if (pressing) return;
    const lists = store.lists();
    const open = lists.find((list) => list.id === openId);
    const problem = [...errors].find(([id]) => lists.some((list) => list.id === id))?.[1];

    // A sync that brought nothing new must not disturb what the user is doing.
    const snapshot = JSON.stringify([lists, openId, watcher.live, [...errors].map(([id, error]) => [id, error.code, error.message])]);
    if (snapshot === rendered) return;
    rendered = snapshot;

    const focused = document.activeElement?.dataset.key;

    $("#server").textContent = problem ? errorText(problem) : "";
    $("#lists").replaceChildren(...lists.map(renderListLink));
    $("#app").classList.toggle("showing-list", Boolean(open));
    $("#home").hidden = Boolean(open);
    $("#list").hidden = !open;
    document.title = open ? `${open.name.value} – PocketSync` : "PocketSync";
    if (open) renderList(open);
    closeEditOfDeletedItem(open);

    if (focused) document.querySelector(`[data-key="${CSS.escape(focused)}"]`)?.focus();
}

function renderListLink(list) {
    const left = visibleItems(list).filter((item) => !item.checked.value).length;
    const link = element("a", {href: `#/list/${list.id}`, data: {key: `list-${list.id}`}},
        element("span", {className: "name", textContent: list.name.value}),
        element("span", {className: "count", textContent: left, title: `${left} left to buy`}));
    if (list.id === openId) link.setAttribute("aria-current", "page");
    return element("li", {}, link);
}

function renderList(list) {
    const items = visibleItems(list);
    const anyChecked = items.some((item) => item.checked.value);

    $("#list-name").textContent = list.name.value;
    renderSyncState(list);
    $("#gone").hidden = !list.gone;
    $("#share").hidden = list.gone;
    $("#add").hidden = list.gone;
    $("#uncheck-all").disabled = $("#remove-checked").disabled = !anyChecked;
    $("#empty").hidden = items.length > 0 || list.gone;

    const groups = Map.groupBy(items, (item) => shownCategory(item.category.value));
    const shown = sortCategories([...groups.keys()], list.categoryOrder?.value);
    $("#items").replaceChildren(...shown.map((code, index) =>
        renderCategory(code, groups.get(code), index === 0, index === shown.length - 1)));
}

function renderSyncState(list) {
    const state = $("#sync-state");
    const error = errors.get(list.id);
    state.classList.toggle("problem", Boolean(error) || list.gone);
    if (list.gone) state.textContent = "No longer shared";
    else if (error) state.textContent = hasChanges(list) ? "Changes not sent yet" : "Not up to date";
    else if (hasChanges(list)) state.textContent = "Syncing…";
    else state.textContent = watcher.live ? "Synced, live" : "Synced";
}

function renderCategory(code, items, first, last) {
    const name = CATEGORIES.get(code);
    const move = (step, label, symbol, disabled) => element("button", {
        type: "button", className: "move", textContent: symbol, disabled, title: label,
        data: {key: `move-${code}-${step}`, move: step, code},
        attributes: {"aria-label": `${label}: ${name}`},
    });

    items.sort((a, b) => a.checked.value - b.checked.value
        || a.name.value.localeCompare(b.name.value) || (a.id < b.id ? -1 : 1));

    return element("section", {className: "category-group", data: {category: code}},
        element("header", {},
            element("span", {className: "swatch"}),
            element("h3", {textContent: name}),
            move(-1, "Move category up", "↑", first),
            move(1, "Move category down", "↓", last)),
        element("ul", {className: "items"}, ...items.map(renderItem)));
}

function renderItem(item) {
    const amount = `${item.amount.value ?? ""}${item.unit.value ?? ""}`;
    return element("li", {className: item.checked.value ? "checked" : ""},
        element("label", {},
            element("input", {type: "checkbox", checked: item.checked.value, data: {key: `check-${item.id}`, check: item.id}}),
            ...(amount ? [element("span", {className: "amount", textContent: amount})] : []),
            element("span", {className: "name", textContent: item.name.value})),
        element("button", {
            type: "button", textContent: "Edit", data: {key: `edit-${item.id}`, edit: item.id},
            attributes: {"aria-label": `Edit ${item.name.value}`},
        }));
}

let toastTimer;

function toast(text, undo) {
    const node = $("#toast");
    const button = $("button", node);
    $("span", node).textContent = text;
    button.hidden = !undo;
    button.onclick = () => {
        node.hidden = true;
        undo();
    };
    node.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
        node.hidden = true;
    }, TOAST_DURATION);
}

// --- Dialogs -----------------------------------------------------------------------------------------

/**
 * Asks for one line of text. `submit` gets the text and may throw an error to keep the dialog open.
 */
function askText({title, hint = "", label, value = "", button, type = "text", maxLength = 500, submit}) {
    const dialog = $("#text-dialog");
    const form = $("form", dialog);
    const input = form.elements.text;
    const confirm = $(".primary", form);

    $("#text-title").textContent = title;
    $("#text-hint").textContent = hint;
    $("#text-label").textContent = label;
    $(".error", form).textContent = "";
    confirm.textContent = button;
    Object.assign(input, {value, type, maxLength});

    form.onsubmit = async (event) => {
        event.preventDefault();
        if (confirm.disabled) return;
        confirm.disabled = true;
        try {
            await submit(input.value.trim());
            dialog.close();
        } catch (error) {
            $(".error", form).textContent = error.code ? errorText(error) : error.message;
        } finally {
            confirm.disabled = false;
        }
    };
    dialog.showModal();
    input.select();
}

function requireName(name) {
    if (!name) throw new Error("Enter a name");
    return name;
}

function askNewList() {
    askText({
        title: "New list", label: "Name", button: "Create", maxLength: 50,
        submit: (name) => {
            const id = store.createList(requireName(name));
            location.hash = `#/list/${id}`;
            sync(id);
        },
    });
}

function askJoin(link = "") {
    askText({
        title: "Join shared list", label: "Share code or link", value: link, button: "Join",
        hint: "Enter the 8 digits somebody told you, or paste the link you got.",
        submit: async (text) => {
            const code = parseShareCode(text);
            let id = parseListId(text);
            if (code) id = await client.joinByCode(code);
            else if (id) await client.join(id);
            else throw new Error("A share code has 8 digits, for example 4829 1357");
            errors.delete(id);
            location.hash = `#/list/${id}`;
            render();
        },
    });
}

function askToken() {
    askText({
        title: "Access token", label: "Token", button: "Save", type: "password",
        value: localStorage.getItem(TOKEN_KEY) ?? "",
        hint: "Only needed if the server was started with API_TOKEN. It is kept in this browser.",
        submit: (token) => {
            if (token) localStorage.setItem(TOKEN_KEY, token);
            else localStorage.removeItem(TOKEN_KEY);
            watcher.restart();
            syncAll();
        },
    });
}

async function showShare() {
    const id = openId;
    const dialog = $("#share-dialog");
    const {code, link} = $("form", dialog).elements;
    const expiry = $("#share-expiry");
    const error = $(".error", dialog);
    const copyCode = $("[data-copy=code]", dialog);

    code.value = expiry.textContent = error.textContent = "";
    code.placeholder = "…";
    copyCode.disabled = true;
    link.value = `${location.origin}${location.pathname}#/join/${id}`;
    dialog.showModal();

    let shareCode;
    let problem;
    try {
        shareCode = await client.getShareCode(id);
    } catch (cause) {
        problem = cause;
    }
    render();
    // The answer may arrive after the dialog was closed and opened for another list.
    if (!link.value.endsWith(id)) return;

    code.placeholder = "";
    if (problem) {
        error.textContent = `No share code: ${errorText(problem)}`;
        return;
    }
    code.value = formatShareCode(shareCode.code);
    copyCode.disabled = false;
    const until = new Date(shareCode.expiresAt).toLocaleString("en", {weekday: "long", hour: "2-digit", minute: "2-digit", hourCycle: "h23"});
    expiry.textContent = `The code works until ${until}.`;
}

async function copy(input) {
    input.select();
    try {
        await navigator.clipboard.writeText(input.value);
    } catch {
        // Browsers offer the clipboard API only over HTTPS and on localhost.
        if (!document.execCommand("copy")) return;
    }
    toast("Copied");
}

function askDelete() {
    $("#delete-dialog .error").textContent = "";
    $("#delete-dialog").showModal();
}

function closeDeletedList() {
    $("#delete-dialog").close();
    location.hash = "#/";
}

let editedId = null;
/** What the dialog showed when it was opened. */
let editedFrom = null;

function editedValues() {
    const {name, amount, unit, category} = $("#edit-dialog form").elements;
    return {
        name: name.value.trim(),
        amount: amount.value.trim() || null,
        unit: unit.value || null,
        category: category.value,
    };
}

function closeEditOfDeletedItem(list) {
    const dialog = $("#edit-dialog");
    const item = list?.items[editedId];
    if (!dialog.open || (item && !item.deleted.value)) return;
    dialog.close();
    toast("This item was deleted on another device");
}

function editItem(itemId) {
    const item = store.get(openId)?.items[itemId];
    if (!item) return;
    editedId = itemId;
    const {name, amount, unit, category} = $("#edit-dialog form").elements;
    name.value = item.name.value;
    amount.value = item.amount.value ?? "";
    fillUnits(unit, item.unit.value);
    category.value = shownCategory(item.category.value);
    editedFrom = editedValues();
    $("#edit-dialog").showModal();
}

function deleteItems(itemIds, text) {
    const listId = openId;
    store.editItems(listId, itemIds, {deleted: true});
    changed(listId);
    toast(text, () => {
        store.editItems(listId, itemIds, {deleted: false});
        changed(listId);
    });
}

// --- Forms -------------------------------------------------------------------------------------------

function fillUnits(select, current = "x") {
    const units = !current || UNITS.includes(current) ? UNITS : [...UNITS, current];
    select.replaceChildren(new Option("–", ""), ...units.map((unit) => new Option(unit)));
    select.value = current ?? "";
}

const fillCategories = (select) =>
    select.replaceChildren(...[...CATEGORIES].map(([code, name]) => new Option(name, code)));

/** The user picked a category for the item being added, so typing must not change it any more. */
let categoryPicked = false;

function setUpAddForm() {
    const form = $("#add");
    const {name, amount, unit, category} = form.elements;

    name.addEventListener("input", () => {
        if (!categoryPicked) category.value = suggestions.get(name.value.trim().toLowerCase()) ?? DEFAULT_CATEGORY;
    });
    category.addEventListener("change", () => {
        categoryPicked = true;
    });
    form.addEventListener("submit", (event) => {
        event.preventDefault();
        if (!name.value.trim()) return;
        store.addItem(openId, {
            name: name.value.trim(),
            category: category.value,
            amount: amount.value.trim() || null,
            unit: unit.value || null,
        });
        resetAddForm();
        name.focus();
        changed();
    });
}

function resetAddForm() {
    const {name, amount, unit, category} = $("#add").elements;
    name.value = "";
    amount.value = "1";
    unit.value = "x";
    category.value = DEFAULT_CATEGORY;
    categoryPicked = false;
}

async function loadSuggestions() {
    const items = await (await fetch("assets/items.json")).json();
    suggestions = new Map(Object.entries(items).map(([name, code]) => [name.toLowerCase(), code]));
    $("#suggestions").replaceChildren(...Object.keys(items).map((name) => new Option(name)));
}

// --- Navigation --------------------------------------------------------------------------------------

function navigate() {
    const [, page, id] = location.hash.split("/");

    if (page === "join" && parseListId(id ?? "")) {
        const listId = parseListId(id);
        const link = location.href;
        const known = store.get(listId);
        // Replaced, so that going back does not ask again.
        history.replaceState(null, "", known && !known.gone ? `#/list/${listId}` : "#/");
        if (!known || known.gone) askJoin(link);
        return navigate();
    }

    const previous = openId;
    openId = page === "list" && store.get(id) ? id : null;
    if (openId !== previous) resetAddForm();
    render();
    if (openId) sync(openId);
}

// --- Start -------------------------------------------------------------------------------------------

document.querySelectorAll("select[name=category]").forEach(fillCategories);
document.querySelectorAll("select[name=unit]").forEach((select) => fillUnits(select));
setUpAddForm();

$("#new-list").onclick = askNewList;
$("#join-list").onclick = () => askJoin();
$("#token").onclick = askToken;
$("#share").onclick = showShare;
$("#delete-list").onclick = askDelete;

$("#rename").onclick = () => {
    const id = openId;
    askText({
        title: "Rename list", label: "Name", button: "Rename", maxLength: 50, value: store.get(id).name.value,
        submit: (name) => {
            store.renameList(id, requireName(name));
            changed(id);
        },
    });
};

$("#uncheck-all").onclick = () => {
    store.editItems(openId, visibleItems(store.get(openId)).map((item) => item.id), {checked: false});
    changed();
};

$("#remove-checked").onclick = () => {
    const checked = visibleItems(store.get(openId)).filter((item) => item.checked.value).map((item) => item.id);
    deleteItems(checked, checked.length === 1 ? "1 item removed" : `${checked.length} items removed`);
};

$("#reshare").onclick = () => {
    store.reshare(openId);
    changed();
};

$("#forget").onclick = $("#delete-here").onclick = () => {
    store.remove(openId);
    closeDeletedList();
};

$("#delete-everywhere").onclick = async (event) => {
    event.target.disabled = true;
    try {
        await client.deleteForEveryone(openId);
        closeDeletedList();
    } catch (error) {
        $("#delete-dialog .error").textContent = errorText(error);
    } finally {
        event.target.disabled = false;
    }
};

$("#items").addEventListener("change", (event) => {
    const id = event.target.dataset.check;
    if (!id) return;
    store.editItems(openId, [id], {checked: event.target.checked});
    changed();
});

$("#items").addEventListener("click", (event) => {
    const button = event.target.closest("button");
    if (button?.dataset.edit) editItem(button.dataset.edit);
    if (button?.dataset.move) {
        const list = store.get(openId);
        const codes = [...new Set(visibleItems(list).map((item) => shownCategory(item.category.value)))];
        const order = list.categoryOrder?.value;
        const moved = moveCategory(sortCategories(codes, order), order, button.dataset.code, Number(button.dataset.move));
        if (!moved) return;
        store.setCategoryOrder(openId, moved);
        changed();
    }
});

$("#edit-dialog form").addEventListener("submit", () => {
    // Only what the user changed: the other fields may have been changed elsewhere in the meantime.
    const values = Object.fromEntries(Object.entries(editedValues())
        .filter(([field, value]) => value !== editedFrom[field] && !(field === "name" && !value)));
    store.editItems(openId, [editedId], values);
    changed();
});

$("#delete-item").onclick = () => {
    const item = store.get(openId)?.items[editedId];
    $("#edit-dialog").close();
    if (item) deleteItems([editedId], `“${item.name.value}” deleted`);
};

document.querySelectorAll("dialog button[value=cancel]").forEach((button) => {
    button.onclick = () => button.closest("dialog").close();
});
document.querySelectorAll("[data-copy]").forEach((button) => {
    button.onclick = () => copy(button.closest("form").elements[button.dataset.copy]);
});

addEventListener("hashchange", navigate);
// Another tab changed a list.
addEventListener("storage", render);
addEventListener("online", () => {
    watcher.restart();
    syncAll();
});
document.addEventListener("visibilitychange", () => {
    watch();
    if (!document.hidden) syncAll();
});
addEventListener("pointerdown", () => {
    pressing = true;
}, true);
for (const type of ["pointerup", "pointercancel", "blur"]) {
    addEventListener(type, () => {
        pressing = false;
        // After the click that follows.
        setTimeout(render);
    });
}
setInterval(() => {
    const list = document.hidden || !openId ? null : store.get(openId);
    if (list && (!watcher.live || hasChanges(list))) sync(openId);
}, OPEN_LIST_INTERVAL);
setInterval(() => {
    if (!document.hidden) syncAll();
}, ALL_LISTS_INTERVAL);

$("#app").hidden = false;
navigate();
syncAll();
loadSuggestions().catch(() => {});
