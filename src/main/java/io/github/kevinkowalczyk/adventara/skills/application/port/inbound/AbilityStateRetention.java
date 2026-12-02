package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import java.time.Duration;
import java.util.UUID;

/** Lifecycle of the transient ability state (cooldowns and active effects) of one player. */
public interface AbilityStateRetention {
    /**
     * @param player player whose state is inspected
     * @return the longest remaining time of any cooldown or active effect, never negative
     */
    Duration longestRemaining(UUID player);

    /**
     * Drops all cooldowns and active effects of the player. A failure while removing one kind of
     * state is logged and does not prevent removing the other.
     *
     * @param player player whose state is removed
     */
    void forget(UUID player);
}
