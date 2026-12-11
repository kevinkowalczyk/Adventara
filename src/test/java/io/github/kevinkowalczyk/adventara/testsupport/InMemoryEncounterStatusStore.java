package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Map-backed status store; players are loaded by seeding at least one status. */
public final class InMemoryEncounterStatusStore implements EncounterStatusStore {
    private final Map<UUID, Map<EncounterId, EncounterStatus>> statuses = new HashMap<>();
    private int dirtyMarks;

    /** Seeds a status and thereby loads the player, without marking anything dirty. */
    public void put(UUID player, EncounterId encounterId, EncounterStatus status) {
        statuses.computeIfAbsent(player, ignored -> new HashMap<>()).put(encounterId, status);
    }

    public int dirtyMarks() {
        return dirtyMarks;
    }

    @Override
    public Optional<EncounterStatus> get(UUID player, EncounterId encounterId) {
        return Optional.ofNullable(statuses.getOrDefault(player, Map.of()).get(encounterId));
    }

    @Override
    public PlayerEncounterStatuses getAll(UUID player) {
        return new PlayerEncounterStatuses(player, statuses.getOrDefault(player, Map.of()));
    }

    @Override
    public boolean compareAndSet(UUID player, EncounterId encounterId,
                                 EncounterStatus expected, EncounterStatus status) {
        Map<EncounterId, EncounterStatus> playerStatuses = statuses.get(player);
        if (playerStatuses == null || playerStatuses.get(encounterId) != expected) {
            return false;
        }
        playerStatuses.put(encounterId, status);
        dirtyMarks++;
        return true;
    }
}
