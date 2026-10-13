package de.htwsaar.stl.adventara.bukkit.actionbar;

/** Relative priority for features that share a player's action bar. */
public enum ActionbarPriority {
    WAYFINDER(1),
    ABILITY(2),
    DIALOG(3);

    private final int rank;

    ActionbarPriority(int rank) {
        this.rank = rank;
    }

    int rank() {
        return rank;
    }
}
