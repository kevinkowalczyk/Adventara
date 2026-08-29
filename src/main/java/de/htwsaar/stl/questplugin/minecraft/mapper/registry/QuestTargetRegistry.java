package de.htwsaar.stl.questplugin.minecraft.mapper.registry;

import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import de.htwsaar.stl.questplugin.minecraft.mapper.EntityKillMapper;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class QuestTargetRegistry {

    private final Map<QuestTargetType, List<Material>> blockSources = new EnumMap<>(QuestTargetType.class);
    private final Map<QuestTargetType, List<EntityType>> entitySources = new EnumMap<>(QuestTargetType.class);

    public QuestTargetRegistry(BlockMapper blockMapper, EntityKillMapper entityMapper) {
        blockMapper.getAll().forEach((material, mapping) ->
                mapping.questTargetType().ifPresent(type ->
                        blockSources.computeIfAbsent(type, t -> new ArrayList<>())
                                .add(material))
        );

        entityMapper.getAll().forEach((entity, mapping) ->
                mapping.questTargetType().ifPresent(type ->
                        entitySources.computeIfAbsent(type, t -> new ArrayList<>())
                                .add(entity))
        );
    }

    public List<Material> getBlockSources(QuestTargetType type) {
        return blockSources.getOrDefault(type, Collections.emptyList());
    }

    public List<EntityType> getEntitySources(QuestTargetType type) {
        return entitySources.getOrDefault(type, Collections.emptyList());
    }
}