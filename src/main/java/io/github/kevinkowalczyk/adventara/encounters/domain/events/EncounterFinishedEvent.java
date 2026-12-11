package io.github.kevinkowalczyk.adventara.encounters.domain.events;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/** Records one terminal result, independently of entity cleanup, for the originating login. */
public record EncounterFinishedEvent(
        UUID sessionId,
        UUID playerId,
        EncounterId encounterId,
        long playerGeneration,
        EncounterOutcome outcome
) implements DomainEvent {
    public EncounterFinishedEvent {
        Objects.requireNonNull(sessionId, "sessionId");
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(encounterId, "encounterId");
        Objects.requireNonNull(outcome, "outcome");
        if (playerGeneration <= 0) {
            throw new IllegalArgumentException("Encounter ID and login generation must be valid");
        }
    }
}
