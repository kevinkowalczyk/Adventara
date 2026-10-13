package de.htwsaar.stl.adventara.bukkit.actionbar;

import java.time.Duration;

/**
 * Relative priority for features that share a player's action bar, and how long a message keeps
 * lower priorities away. Menu feedback is held longer so it stays readable.
 */
public enum ActionbarPriority {
    WAYFINDER(1, Duration.ofSeconds(1)),
    ABILITY(2, Duration.ofSeconds(1)),
    FEEDBACK(3, Duration.ofSeconds(3)),
    DIALOG(4, Duration.ofSeconds(1));

    private final int rank;
    private final long holdNanos;

    ActionbarPriority(int rank, Duration hold) {
        this.rank = rank;
        this.holdNanos = hold.toNanos();
    }

    int rank() {
        return rank;
    }

    long holdNanos() {
        return holdNanos;
    }
}
