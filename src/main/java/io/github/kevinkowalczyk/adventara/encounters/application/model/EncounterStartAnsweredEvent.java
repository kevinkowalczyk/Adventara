package io.github.kevinkowalczyk.adventara.encounters.application.model;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/**
 * Tells interested features how a player's encounter start request was answered, so they can
 * inform the player without the encounter feature knowing about them.
 *
 * @param playerId player who asked to start the encounter
 * @param result answer to the start request
 */
public record EncounterStartAnsweredEvent(UUID playerId, EncounterStartResult result)
        implements DomainEvent {
    public EncounterStartAnsweredEvent {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(result, "result");
    }
}
