package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.EntityKillMapping;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
public class EntityKillMapper {

    private final Map<EntityType, EntityKillMapping> template = new EnumMap<>(EntityType.class);

    public EntityKillMapper() {
        template.put(EntityType.ZOMBIE,     mapping(AbilityType.COMBAT, QuestTargetType.GOBLIN, 2));
        template.put(EntityType.SKELETON,   mapping(AbilityType.COMBAT, QuestTargetType.ARCHER, 5));
        template.put(EntityType.SPIDER,     mapping(AbilityType.COMBAT, QuestTargetType.SPIDER, 3));

        template.put(EntityType.COW,        mapping(null, QuestTargetType.COW, 0)); // No XP and Ability, but may be needed for Quests
    }

    private EntityKillMapping mapping(AbilityType ability, QuestTargetType questTargetType, int xp) {
        Optional<EntityKillMapping.AbilityGain> gain = ability == null
                ? Optional.empty()
                : Optional.of(new EntityKillMapping.AbilityGain(ability, xp));

        return new EntityKillMapping(gain, Optional.ofNullable(questTargetType));
    }

    public Optional<EntityKillMapping> resolve(EntityType entityType) {

        if (template.containsKey(entityType)) {
            return Optional.ofNullable(template.get(entityType));
        }

        return Optional.empty();
    }
}