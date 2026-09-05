package de.htwsaar.stl.questplugin.npc;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class YamlNpcRepositoryImpl implements NpcRepository {

    private final Map<String, NpcDefinition> npcsById;

    public YamlNpcRepositoryImpl(List<NpcDefinition> definitions) {
        npcsById = definitions.stream()
                .collect(
                        Collectors.toMap(
                                NpcDefinition::getId,
                                Function.identity()
                        )
                );
    }

    @Override
    public Optional<NpcDefinition> find(String npcId) {

        if (npcId == null) {
            return Optional.empty();
        }

        return Optional.of(npcsById.get(npcId));
    }

    @Override
    public List<NpcDefinition> findByChunk(UUID worldId, int chunkX, int chunkZ) {
        return List.of();
    }

    @Override
    public List<NpcDefinition> findAll() {
        return npcsById.values().stream().toList();
    }

    @Override
    public boolean exists(String npcId) {
        return npcsById.containsKey(npcId);
    }
}