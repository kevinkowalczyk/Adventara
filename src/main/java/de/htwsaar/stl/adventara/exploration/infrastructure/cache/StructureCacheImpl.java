package de.htwsaar.stl.adventara.exploration.infrastructure.cache;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static de.htwsaar.stl.adventara.blocktracker.domain.ChunkKeys.of;

@Component
public class StructureCacheImpl implements StructureCache {

    // Immutable geometry lets movement readers use non-blocking map lookups.
    private final Map<UUID, Map<Long, Set<StructureLocation>>> structuresByWorld =
            new ConcurrentHashMap<>();

    @Override
    public boolean containsChunk(UUID worldId, int chunkX, int chunkZ) {
        Map<Long, Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
        return chunks != null && chunks.containsKey(of(chunkX, chunkZ));
    }

    @Override
    public Set<StructureLocation> getStructures(UUID worldId, int chunkX, int chunkZ) {
        Map<Long, Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
        if (chunks == null) {
            return Set.of();
        }

        return chunks.getOrDefault(of(chunkX, chunkZ), Set.of());
    }

    @Override
    public void putStructures(
            UUID worldId,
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
    public void removeChunk(UUID worldId, int chunkX, int chunkZ) {
        structuresByWorld.computeIfPresent(worldId, (ignored, chunks) -> {
            chunks.remove(of(chunkX, chunkZ));
            return chunks.isEmpty() ? null : chunks;
        });
    }

    @Override
    public void removeWorld(UUID worldId) {
        structuresByWorld.remove(worldId);
    }

}
