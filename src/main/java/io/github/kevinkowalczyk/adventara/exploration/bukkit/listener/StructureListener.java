package io.github.kevinkowalczyk.adventara.exploration.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.LoadedStructureIndex;
import io.github.kevinkowalczyk.adventara.exploration.bukkit.adapter.StructureMapper;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.springframework.stereotype.Component;

/** Scans loaded chunks for supported structures and keeps the loaded-structure index current. */
@Component
@RequiredArgsConstructor
public class StructureListener implements Listener {
    private final LoadedStructureIndex index;
    private final StructureMapper structureMapper;

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();
        Set<StructureLocation> structureLocations = new HashSet<>();

        for (GeneratedStructure structure : chunk.getStructures()) {
            structureMapper.map(structure)
                    .ifPresent(structureLocations::add);
        }
        index.chunkLoaded(WorldId.of(chunk.getWorld().getUID()), chunk.getX(), chunk.getZ(), structureLocations);
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        index.chunkUnloaded(WorldId.of(chunk.getWorld().getUID()), chunk.getX(), chunk.getZ());
    }
}
