package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.StructureLocationStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys.of;

@Component
public final class StructureCache implements StructureLocationStore {

    // Immutable geometry lets movement readers use non-blocking map lookups.
    private final Map<WorldId, Map<Long, Set<StructureLocation>>> structuresByWorld =
            new ConcurrentHashMap<>();


    @Override
    public Set<StructureLocation> getStructures(WorldId worldId, int chunkX, int chunkZ) {
        Map<Long, Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
        if (chunks == null) {
            return Set.of();
        }

        return chunks.getOrDefault(of(chunkX, chunkZ), Set.of());
    }

    @Override
    public void putStructures(
            WorldId worldId,
            int chunkX,
            int chunkZ,
            Set<StructureLocation> structures
    ) {
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(structures, "structures");

        Set<StructureLocation> snapshot = Set.copyOf(structures);

        structuresByWorld.compute(worldId, (ignored, chunks) -> {
            if (chunks == null) {
                chunks = new ConcurrentHashMap<>();
            }
            chunks.put(of(chunkX, chunkZ), snapshot);
            return chunks;
        });
    }

    @Override
    public void removeChunk(WorldId worldId, int chunkX, int chunkZ) {
        structuresByWorld.computeIfPresent(worldId, (ignored, chunks) -> {
            chunks.remove(of(chunkX, chunkZ));
            return chunks.isEmpty() ? null : chunks;
        });
    }


}
