package de.htwsaar.stl.adventara.exploration.application.service;

import de.htwsaar.stl.adventara.exploration.application.port.StructureLocationStore;
import de.htwsaar.stl.adventara.exploration.application.port.inbound.LoadedStructureIndex;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Maintains the chunk index of structures in the structure location store. */
@Service
@RequiredArgsConstructor
public class LoadedStructureIndexService implements LoadedStructureIndex {
    private final StructureLocationStore structures;

    @Override
    public void chunkLoaded(UUID worldId, int chunkX, int chunkZ, Set<StructureLocation> found) {
        structures.putStructures(worldId, chunkX, chunkZ, found);
    }

    @Override
    public void chunkUnloaded(UUID worldId, int chunkX, int chunkZ) {
        structures.removeChunk(worldId, chunkX, chunkZ);
    }
}
