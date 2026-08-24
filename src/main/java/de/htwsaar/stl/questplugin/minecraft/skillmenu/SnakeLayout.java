package de.htwsaar.stl.questplugin.minecraft.skillmenu;

public final class SnakeLayout {

    private static final int ROWS = 5;
    private static final int WIDTH = 9;

    private SnakeLayout() {
    }

    /*
    Index:
     0   1   2   3   4   5   6   7   8
     9  10  11  12  13  14  15  16  17
    18  19  20  21  22  23  24  25  26
    27  28  29  30  31  32  33  34  35
    36  37  38  39  40  41  42  43  44
    45  46  47  48  49  50  51  52  53

    Level   | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
    Slot    | 0 | 9 | 18| 27| 36| 37| 38| 29| 20|

     */

    public static int slotForLevel(int level) {
        int index = level - 1;

        if (index < ROWS) {
            return index * WIDTH;
        }

        int remaining = index - ROWS;

        int group = remaining / (ROWS + 1);
        int pos = remaining % (ROWS + 1);

        int column = group * 2 + 1;

        if (group % 2 == 0) {
            if (pos == 0) {
                return (ROWS - 1) * WIDTH + column;
            }

            return (ROWS - pos) * WIDTH + (column + 1);
        } else {
            if (pos == 0) {
                return column;
            }

            return (pos - 1) * WIDTH + (column + 1);
        }
    }
}