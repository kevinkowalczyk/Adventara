package io.github.kevinkowalczyk.adventara.blocktracker.bukkit;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.ChunkTracking;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.springframework.stereotype.Component;

/**
 * Starts tracking for chunks that were already loaded when the plugin was enabled and whose
 * {@code ChunkLoadEvent} was therefore missed. Worlds need no registration: the tracker
 * addresses them by {@code WorldId}.
 */
@Component
@RequiredArgsConstructor
public class LoadedChunkInitializer {

    private final ChunkTracking chunkTracking;

    /** Has to be invoked from {@code onEnable} after Flyway migrated, on the main thread. */
    public void initialize() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                chunkTracking.chunkLoaded(WorldId.of(world.getUID()), chunk.getX(), chunk.getZ(), false);
            }
        }
    }
}
