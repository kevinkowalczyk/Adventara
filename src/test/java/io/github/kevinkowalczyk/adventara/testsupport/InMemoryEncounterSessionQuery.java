package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Small in-memory session query for encounter Bukkit adapter tests. */
public final class InMemoryEncounterSessionQuery implements EncounterSessionQuery {
    private final Map<EncounterId, EncounterSession> byEncounter = new HashMap<>();
    private final Map<UUID, EncounterSession> byEntity = new HashMap<>();

    public void put(EncounterSession session) {
        byEncounter.put(session.encounterId(), session);
        session.entityIds().forEach(entityId -> byEntity.put(entityId, session));
    }

    public void clear() {
        byEncounter.clear();
        byEntity.clear();
    }

    @Override
    public List<EncounterSession> findSessionsForPlayer(UUID playerId) {
        return byEncounter.values().stream()
                .filter(session -> session.playerId().equals(playerId))
                .toList();
    }

    @Override
    public Optional<EncounterSession> findSession(EncounterId encounterId) {
        return Optional.ofNullable(byEncounter.get(encounterId));
    }

    @Override
    public Optional<EncounterSession> findSessionByEntity(UUID entityId) {
        return Optional.ofNullable(byEntity.get(entityId));
    }
}

