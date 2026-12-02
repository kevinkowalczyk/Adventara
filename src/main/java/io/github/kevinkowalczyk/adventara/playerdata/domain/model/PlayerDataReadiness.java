package io.github.kevinkowalczyk.adventara.playerdata.domain.model;

import java.util.Objects;

/**
 * Immutable readiness state associated with one player-data login generation.
 *
 * @param generation the login generation represented by this snapshot, or zero when no session
 *                   entry is available
 * @param state readiness of that generation, or {@code UNAVAILABLE} when no login is active
 */
public record PlayerDataReadiness(long generation, PlayerDataReadinessState state) {

    public PlayerDataReadiness {
        Objects.requireNonNull(state, "state");
    }
}
