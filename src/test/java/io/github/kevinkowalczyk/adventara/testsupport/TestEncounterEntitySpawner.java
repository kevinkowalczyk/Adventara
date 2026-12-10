package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** In-memory platform adapter for Spring integration tests; no Minecraft entities are created. */
public class TestEncounterEntitySpawner implements EncounterEntitySpawner {
    private final ConcurrentMap<UUID, EncounterSession> entities = new ConcurrentHashMap<>();

    @Override
    public CompletionStage<UUID> spawn(EncounterSession session, EncounterSpawn spawn,
                                       EnemyKey target) {
        UUID entityId = UUID.randomUUID();
        entities.put(entityId, session);
        return CompletableFuture.completedStage(entityId);
    }

    @Override
    public CompletionStage<Void> remove(UUID entityId) {
        entities.remove(entityId);
        return CompletableFuture.completedStage(null);
    }

    public Map<UUID, EncounterSession> spawnedEntities() {
        return Map.copyOf(entities);
    }
}
