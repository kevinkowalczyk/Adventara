package io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import java.util.UUID;

/** Reads readiness for the player's current login generation. */
public interface PlayerDataReadinessQuery {

    /**
     * Returns whether the player's current generation is loading, ready, failed or unavailable.
     *
     * <p>This synchronous in-memory query may run on any thread. It does not load data or mutate
     * player state. The returned generation identifies the state snapshot.</p>
     *
     * @param playerId the player whose readiness is read
     * @return immutable readiness and generation, with {@code UNAVAILABLE} when no login is active
     * @throws NullPointerException if the player identifier is {@code null}
     */
    PlayerDataReadiness getReadiness(UUID playerId);
}
