package io.github.kevinkowalczyk.adventara.encounters.domain.model;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Immutable snapshot of one player's encounter outcomes, indexed by encounter ID. */
public record PlayerEncounterStatuses(UUID player, Map<EncounterId, EncounterStatus> statuses) {

    public PlayerEncounterStatuses {
        Objects.requireNonNull(player, "player");
        statuses = Map.copyOf(statuses);
    }

    public static PlayerEncounterStatuses empty(UUID player) {
        return new PlayerEncounterStatuses(player, Map.of());
    }

    public Optional<EncounterStatus> statusOf(EncounterId encounterId) {
        return Optional.ofNullable(statuses.get(encounterId));
    }

    public boolean isEmpty() {
        return statuses.isEmpty();
    }
}
