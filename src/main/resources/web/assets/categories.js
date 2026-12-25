// PocketPlan's fixed categories, in the order the app lists them.

export const DEFAULT_CATEGORY = "So";

export const CATEGORIES = new Map([
    ["So", "Other"],
    ["Ob", "Fruits & Vegetables"],
    ["Gt", "Drinks"],
    ["Nu", "Pasta & Grains"],
    ["Bw", "Bread & Pastries"],
    ["Km", "Dairy"],
    ["Kf", "Meat"],
    ["Ve", "Vegan"],
    ["Tk", "Frozen"],
    ["Ko", "Canned & Ready-made"],
    ["Fr", "Breakfast & Co."],
    ["Gw", "Spices & Co."],
    ["Ha", "Household"],
    ["Sn", "Snacks"],
    ["Bz", "Baking Ingredients"],
    ["Dr", "Drugstore & Cosmetics"],
    ["Al", "Alcoholic Beverages"],
]);

export const UNITS = ["x", "kg", "g", "L", "ml"];

/**
 * The category an item is shown in. A code from a newer app is shown as "Other"; the item keeps its code
 * until the user picks another category.
 */
export const shownCategory = (code) => (CATEGORIES.has(code) ? code : DEFAULT_CATEGORY);

/** The given category codes in the order the list wants them; the rest follow in the app's order. */
export function sortCategories(codes, order) {
    const wanted = (order ?? []).filter((code) => codes.includes(code));
    const rest = [...CATEGORIES.keys()].filter((code) => codes.includes(code) && !wanted.includes(code));
    return [...new Set(wanted), ...rest];
}

/** The new category order after swapping two neighbours. Codes that are not shown stay behind the others. */
export function moveCategory(shown, order, code, step) {
    const moved = [...shown];
    const from = moved.indexOf(code);
    const to = from + step;
    if (from < 0 || to < 0 || to >= moved.length) return null;
    [moved[from], moved[to]] = [moved[to], moved[from]];
    return [...moved, ...(order ?? []).filter((other) => !moved.includes(other))];
}
