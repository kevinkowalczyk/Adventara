package io.github.kevinkowalczyk.adventara.bukkit.gui;

/** The clicks a menu reacts to, in the order their hints are listed. */
public enum ClickKind {
    LEFT("Left-click"),
    RIGHT("Right-click"),
    SHIFT_LEFT("Shift + Left-click");

    private final String label;

    ClickKind(String label) {
        this.label = label;
    }

    /** @return the player-facing name of the click used in hints */
    public String label() {
        return label;
    }
}
