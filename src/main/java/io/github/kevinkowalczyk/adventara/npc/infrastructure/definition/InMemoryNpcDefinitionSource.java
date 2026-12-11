package io.github.kevinkowalczyk.adventara.npc.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcDefinitionSource;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Serves the NPC definitions loaded at startup from memory. */
@Component
public class InMemoryNpcDefinitionSource implements NpcDefinitionSource {
    private final Map<NpcId, NpcDefinition> npcsById = new LinkedHashMap<>();
    private final Map<String, Long2ObjectMap<List<NpcDefinition>>> npcsByChunk = new HashMap<>();

    public InMemoryNpcDefinitionSource(List<NpcDefinition> definitions) {
        for (NpcDefinition definition : definitions) {
            if (npcsById.putIfAbsent(definition.id(), definition) != null) {
                throw new IllegalStateException("Duplicate NPC id: " + definition.id());
            }
            long chunkKey = ChunkKeys.of(
                    ChunkKeys.chunkCoord(definition.x()), ChunkKeys.chunkCoord(definition.z()));
            npcsByChunk
                    .computeIfAbsent(definition.world(), world -> new Long2ObjectOpenHashMap<>())
                    .computeIfAbsent(chunkKey, key -> new ArrayList<>())
                    .add(definition);
        }
    }

    @Override
    public Optional<NpcDefinition> find(NpcId npcId) {
        return npcId == null ? Optional.empty() : Optional.ofNullable(npcsById.get(npcId));
    }

    @Override
    public List<NpcDefinition> findByChunk(String worldName, int chunkX, int chunkZ) {
        Long2ObjectMap<List<NpcDefinition>> chunks = npcsByChunk.get(worldName);
        if (chunks == null) {
            return Collections.emptyList();
        }
        return chunks.getOrDefault(ChunkKeys.of(chunkX, chunkZ), Collections.emptyList());
    }

    @Override
    public List<NpcDefinition> all() {
        return List.copyOf(npcsById.values());
    }
}
