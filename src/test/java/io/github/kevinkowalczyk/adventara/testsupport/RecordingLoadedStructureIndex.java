package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.LoadedStructureIndex;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Captures the chunk scan lifecycle sent to the exploration index. */
public final class RecordingLoadedStructureIndex implements LoadedStructureIndex {
    private final List<ChunkLoad> loads = new ArrayList<>();
    private final List<ChunkUnload> unloads = new ArrayList<>();

    @Override
    public void chunkLoaded(WorldId worldId, int chunkX, int chunkZ, Set<StructureLocation> structures) {
        loads.add(new ChunkLoad(worldId, chunkX, chunkZ, Set.copyOf(structures)));
    }

    @Override
    public void chunkUnloaded(WorldId worldId, int chunkX, int chunkZ) {
        unloads.add(new ChunkUnload(worldId, chunkX, chunkZ));
    }

    public List<ChunkLoad> loads() {
        return List.copyOf(loads);
    }

    public List<ChunkUnload> unloads() {
        return List.copyOf(unloads);
    }

    public record ChunkLoad(WorldId worldId, int x, int z, Set<StructureLocation> structures) {}

    public record ChunkUnload(WorldId worldId, int x, int z) {}
}

