package de.htwsaar.stl.adventara.encounters.domain.events;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import java.util.Objects;
import java.util.UUID;

/** Reports one committed transition; concurrent event delivery can differ from commit order. */
public record EncounterStatusUpdatedEvent(
        UUID player, String encounterId, EncounterStatus previousStatus, EncounterStatus status
) {
    public EncounterStatusUpdatedEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(encounterId, "encounterId");
        Objects.requireNonNull(previousStatus, "previousStatus");
        Objects.requireNonNull(status, "status");
    }
}
