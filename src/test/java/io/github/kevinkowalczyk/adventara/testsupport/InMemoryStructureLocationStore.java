package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.StructureLocationStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Map-backed structure index for application tests. */
public final class InMemoryStructureLocationStore implements StructureLocationStore {
    private final Map<List<Object>, Set<StructureLocation>> chunks = new HashMap<>();

    @Override
    public Set<StructureLocation> getStructures(WorldId worldId, int chunkX, int chunkZ) {
        return chunks.getOrDefault(List.of(worldId, chunkX, chunkZ), Set.of());
    }

    @Override
    public void putStructures(WorldId worldId, int chunkX, int chunkZ, Set<StructureLocation> structures) {
        chunks.put(List.of(worldId, chunkX, chunkZ), Set.copyOf(structures));
    }

    @Override
    public void removeChunk(WorldId worldId, int chunkX, int chunkZ) {
        chunks.remove(List.of(worldId, chunkX, chunkZ));
    }
}
