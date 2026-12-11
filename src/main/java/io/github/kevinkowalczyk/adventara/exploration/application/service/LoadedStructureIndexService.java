package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.StructureLocationStore;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.LoadedStructureIndex;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Maintains the chunk index of structures in the structure location store. */
@Service
@RequiredArgsConstructor
public class LoadedStructureIndexService implements LoadedStructureIndex {
    private final StructureLocationStore structures;

    @Override
    public void chunkLoaded(WorldId worldId, int chunkX, int chunkZ, Set<StructureLocation> found) {
        structures.putStructures(worldId, chunkX, chunkZ, found);
    }

    @Override
    public void chunkUnloaded(WorldId worldId, int chunkX, int chunkZ) {
        structures.removeChunk(worldId, chunkX, chunkZ);
    }
}
