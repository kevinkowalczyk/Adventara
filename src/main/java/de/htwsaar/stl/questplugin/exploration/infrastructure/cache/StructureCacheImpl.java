package de.htwsaar.stl.questplugin.exploration.infrastructure.cache;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureLocation;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static de.htwsaar.stl.questplugin.minecraft.tracker.ChunkKeys.of;

@Component
public class StructureCacheImpl implements StructureCache {

    private final Map<UUID, Long2ObjectMap<Set<StructureLocation>>> structuresByWorld =
            new HashMap<>();

    @Override
    public boolean containsChunk(UUID worldId, int chunkX, int chunkZ) {
        Long2ObjectMap<Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
        return chunks != null && chunks.containsKey(of(chunkX, chunkZ));
    }

    @Override
    public Set<StructureLocation> getStructures(UUID worldId, int chunkX, int chunkZ) {
        Long2ObjectMap<Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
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

        structuresByWorld
                .computeIfAbsent(worldId, ignored -> new Long2ObjectOpenHashMap<>())
                .put(of(chunkX, chunkZ), Set.copyOf(structures));
    }

    @Override
    public void removeChunk(UUID worldId, int chunkX, int chunkZ) {
        Long2ObjectMap<Set<StructureLocation>> chunks = structuresByWorld.get(worldId);
        if (chunks == null) {
            return;
        }

        chunks.remove(of(chunkX, chunkZ));
        if (chunks.isEmpty()) {
            structuresByWorld.remove(worldId);
        }
    }

    @Override
    public void removeWorld(UUID worldId) {
        structuresByWorld.remove(worldId);
    }


}
