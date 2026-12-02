package io.github.kevinkowalczyk.adventara.bukkit.actionbar;

import java.time.Duration;

/**
 * Relative priority for features that share a player's action bar, how long a message keeps
 * lower priorities away, and how long a priority waits at most for a higher one. Menu feedback is
 * held longer so it stays readable, but a running ability countdown only pauses for one second.
 */
public enum ActionbarPriority {
    WAYFINDER(1, Duration.ofSeconds(1), Duration.ofNanos(Long.MAX_VALUE)),
    ABILITY(2, Duration.ofSeconds(1), Duration.ofSeconds(1)),
    FEEDBACK(3, Duration.ofSeconds(3), Duration.ofSeconds(1)),
    DIALOG(4, Duration.ofSeconds(1), Duration.ofSeconds(1));

    private final int rank;
    private final long holdNanos;
    private final long maxWaitNanos;

    ActionbarPriority(int rank, Duration hold, Duration maxWait) {
        this.rank = rank;
        this.holdNanos = hold.toNanos();
        this.maxWaitNanos = maxWait.toNanos();
    }

    int rank() {
        return rank;
    }

    long holdNanos() {
        return holdNanos;
    }

    /** @return how long this priority yields to a higher one before it may display again */
    long waitNanosBehind(ActionbarPriority current) {
        return Math.min(current.holdNanos, maxWaitNanos);
    }
}
