package io.github.kevinkowalczyk.adventara.bukkit.gui;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The shared six-row layout: row 0 is the header with the hub button and tabs, rows 1-4 hold
 * content in columns 1-7, row 5 is the toolbar.
 */
public final class MenuLayout {

    public static final int SIZE = 54;
    public static final int COLUMNS = 9;

    public static final int HUB = 0;
    /** Slots of menu-specific sub-tabs in the header, e.g. the journal's status tabs. */
    public static final List<Integer> SUB_TABS = List.of(1, 2, 3, 4);
    /** Slots of the section tabs (journal, campaigns, skills, achievements) in the header. */
    public static final List<Integer> SECTION_TABS = List.of(5, 6, 7, 8);

    public static final int BACK = 45;
    public static final int TOOL_LEFT = 46;
    public static final int TOOL_LEFT_INNER = 47;
    public static final int PREVIOUS_PAGE = 48;
    public static final int PAGE_INFO = 49;
    public static final int NEXT_PAGE = 50;
    public static final int TOOL_RIGHT_INNER = 51;
    public static final int TOOL_RIGHT = 52;
    public static final int CLOSE = 53;

    /** The 28 content slots, row by row. */
    public static final List<Integer> CONTENT = IntStream.rangeClosed(1, 4)
            .boxed()
            .flatMap(row -> IntStream.rangeClosed(1, 7).mapToObj(column -> slot(row, column)))
            .toList();

    private MenuLayout() {
    }

    public static int slot(int row, int column) {
        return row * COLUMNS + column;
    }

    /**
     * Centers {@code count} entries (at most seven) in the content columns of one row.
     *
     * @return the slots from left to right
     */
    public static List<Integer> centeredRow(int row, int count) {
        int shown = Math.clamp(count, 0, 7);
        int start = 1 + (7 - shown) / 2;
        return IntStream.range(0, shown).mapToObj(index -> slot(row, start + index)).toList();
    }
}
