package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.ChunkTracking;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Captures chunk lifecycle values without retaining Bukkit objects. */
public final class RecordingChunkTracking implements ChunkTracking {
    private final List<ChunkLoad> loads = new ArrayList<>();
    private final List<ChunkUnload> unloads = new ArrayList<>();

    @Override
    public void chunkLoaded(UUID world, int chunkX, int chunkZ, boolean newChunk) {
        loads.add(new ChunkLoad(world, chunkX, chunkZ, newChunk));
    }

    @Override
    public void chunkUnloaded(UUID world, int chunkX, int chunkZ) {
        unloads.add(new ChunkUnload(world, chunkX, chunkZ));
    }

    public List<ChunkLoad> loads() {
        return List.copyOf(loads);
    }

    public List<ChunkUnload> unloads() {
        return List.copyOf(unloads);
    }

    public record ChunkLoad(UUID world, int x, int z, boolean newChunk) {}

    public record ChunkUnload(UUID world, int x, int z) {}
}

