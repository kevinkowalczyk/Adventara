package io.github.kevinkowalczyk.adventara.encounters.domain.events;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Objects;
import java.util.UUID;

/** Reports one committed transition; concurrent event delivery can differ from commit order. */
public record EncounterStatusUpdatedEvent(
        UUID player, EncounterId encounterId, EncounterStatus previousStatus, EncounterStatus status
) implements DomainEvent {
    public EncounterStatusUpdatedEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(encounterId, "encounterId");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(status, "status");
    }
}
