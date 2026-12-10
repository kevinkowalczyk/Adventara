package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.npc.application.model.NpcPresentationResult;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcPresentationUseCase;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Records chunk and shutdown requests received from the NPC Bukkit listener. */
public final class RecordingNpcPresentationUseCase implements NpcPresentationUseCase {
    private final List<Chunk> initialized = new ArrayList<>();
    private final List<Chunk> removed = new ArrayList<>();
    private int shutdownCalls;

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> initializeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    ) {
        initialized.add(new Chunk(worldName, chunkX, chunkZ));
        return CompletableFuture.completedFuture(Map.of());
    }

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> removeChunk(
            String worldName,
            int chunkX,
            int chunkZ
    ) {
        removed.add(new Chunk(worldName, chunkX, chunkZ));
        return CompletableFuture.completedFuture(Map.of());
    }

    @Override
    public CompletionStage<Map<NpcId, NpcPresentationResult>> shutdown() {
        shutdownCalls++;
        return CompletableFuture.completedFuture(Map.of());
    }

    public List<Chunk> initialized() {
        return List.copyOf(initialized);
    }

    public List<Chunk> removed() {
        return List.copyOf(removed);
    }

    public int shutdownCalls() {
        return shutdownCalls;
    }

    public record Chunk(String worldName, int x, int z) {}
}

