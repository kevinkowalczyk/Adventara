package de.htwsaar.stl.adventara.skills.bukkit.menu;

/** A vertical snake with a single connector between neighboring columns. */
public final class SnakeLayout {
    private SnakeLayout() { }

    public static int slotForLevel(int level) {
        return slotForLevel(level, 5, 9);
    }

    /** Returns a relative inventory slot; callers add their row and column offset. */
    public static int slotForLevel(int level, int rows, int columns) {
        if (rows < 1 || columns < 1 || columns > 9 || columns % 2 == 0) {
            throw new IllegalArgumentException("Snake requires positive rows and odd columns up to nine");
        }
        int size = rows + (rows + 1) * ((columns - 1) / 2);
        if (level < 1 || level > size) {
            throw new IllegalArgumentException("Level outside the snake page");
        }
        int index = level - 1;
        if (index < rows) {
            return index * 9;
        }
        int remaining = index - rows;
        int group = remaining / (rows + 1);
        int position = remaining % (rows + 1);
        int column = group * 2 + 1;
        if (position == 0) {
            return (group % 2 == 0 ? rows - 1 : 0) * 9 + column;
        }
        int row = group % 2 == 0 ? rows - position : position - 1;
        return row * 9 + column + 1;
    }
}
