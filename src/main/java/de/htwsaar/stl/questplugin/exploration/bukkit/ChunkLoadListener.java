package de.htwsaar.stl.questplugin.exploration.bukkit;

import de.htwsaar.stl.questplugin.exploration.domain.StructureLocation;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.StructureCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Chunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChunkLoadListener implements Listener {

    private final StructureCache structureCache;
    private final StructureMapper structureMapper;

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();

        Collection<GeneratedStructure> structures = chunk.getStructures();

        UUID worldId = chunk.getWorld().getUID();

        Set<StructureLocation> structureLocations = structures.stream()
                .map(structureMapper::map)
                .flatMap(java.util.Optional::stream)
                .collect(Collectors.toSet());

        structureCache.putStructures(
                worldId,
                chunk.getX(),
                chunk.getZ(),
                structureLocations
        );
    }
}
