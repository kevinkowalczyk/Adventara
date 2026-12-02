package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

/** Centers selection items inside a one-slot border, using three to six inventory rows. */
public final class SkillSelectionLayout {
    private static final int WIDTH = 9;
    private static final int ITEMS_PER_ROW = 7;
    private static final int MAX_ITEMS = 28;

    private SkillSelectionLayout() {
    }

    /**
     * Reserves at least one content row plus a top and bottom border.
     *
     * @param itemCount number of selection items, from zero to 28
     * @return inventory size in slots, always a multiple of nine
     * @throws IllegalArgumentException if the item count exceeds the supported range
     */
    public static int inventorySize(int itemCount) {
        if (itemCount < 0 || itemCount > MAX_ITEMS) {
            throw new IllegalArgumentException("Selection requires between 0 and 28 items");
        }
        int contentRows = (itemCount + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
        return Math.max(3, contentRows + 2) * WIDTH;
    }

    /**
     * Centers each content row and adds spacing when four or fewer items occupy that row.
     *
     * @param index zero-based item index in display order
     * @param itemCount total number of selection items
     * @return slot inside the border, excluding the navigation row
     * @throws IllegalArgumentException if the item count exceeds the supported range
     * @throws IndexOutOfBoundsException if the index does not identify a selection item
     */
    public static int slotForItem(int index, int itemCount) {
        inventorySize(itemCount);
        if (index < 0 || index >= itemCount) {
            throw new IndexOutOfBoundsException("Invalid selection item index: " + index);
        }
        int row = index / ITEMS_PER_ROW;
        int itemsInRow = Math.min(ITEMS_PER_ROW, itemCount - row * ITEMS_PER_ROW);
        int spacing = itemsInRow <= 4 ? 2 : 1;
        int firstColumn = (WIDTH - 1 - (itemsInRow - 1) * spacing) / 2;
        return (row + 1) * WIDTH + firstColumn + (index % ITEMS_PER_ROW) * spacing;
    }
}
