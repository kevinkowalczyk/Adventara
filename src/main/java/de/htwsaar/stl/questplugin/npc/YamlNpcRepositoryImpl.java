package de.htwsaar.stl.questplugin.npc;

import de.htwsaar.stl.questplugin.minecraft.tracker.ChunkKeys;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class YamlNpcRepositoryImpl implements NpcRepository {

    private final Map<String, NpcDefinition> npcsById;
    private final Map<String, Long2ObjectMap<List<NpcDefinition>>> npcsByChunk;

    public YamlNpcRepositoryImpl(List<NpcDefinition> definitions) {
        npcsById = definitions.stream()
                .collect(
                        Collectors.toMap(
                                NpcDefinition::getId,
                                Function.identity()
                        )
                );

        npcsByChunk = new HashMap<>();

        for (NpcDefinition definition : definitions) {
            int chunkX = ChunkKeys.chunkCoord(definition.getX());
            int chunkZ = ChunkKeys.chunkCoord(definition.getZ());
            long chunkKey = ChunkKeys.of(chunkX, chunkZ);

            npcsByChunk
                    .computeIfAbsent(definition.getWorld(), w -> new Long2ObjectOpenHashMap<>())
                    .computeIfAbsent(chunkKey, k -> new ArrayList<>())
                    .add(definition);
        }
    }

    @Override
    public Optional<NpcDefinition> find(String npcId) {

        if (npcId == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(npcsById.get(npcId));
    }

    @Override
    public List<NpcDefinition> findByChunk(String worldId, int chunkX, int chunkZ) {
        Long2ObjectMap<List<NpcDefinition>> chunks = npcsByChunk.get(worldId);

        if (chunks == null) {
            return Collections.emptyList();
        }

        long chunkKey = ChunkKeys.of(chunkX, chunkZ);
        return chunks.getOrDefault(chunkKey, Collections.emptyList());
    }

    @Override
    public List<NpcDefinition> findAll() {
        return npcsById.values().stream().toList();
    }

    @Override
    public boolean exists(String npcId) {
        return npcsById.containsKey(npcId);
    }

    private static long getChunkKey(int chunkX, int chunkZ) {
        return (long) chunkX & 0xFFFFFFFFL
                | ((long) chunkZ & 0xFFFFFFFFL) << 32;
    }
}