package de.htwsaar.stl.questplugin.minecraft.mapper;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.MappingResultRecord;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.EntityType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class EntityKillMapper {

    private final Map<EntityType, MappingResultRecord> template = new EnumMap<>(EntityType.class);

    @PostConstruct
    public void init() {
        template.put(EntityType.ZOMBIE, new MappingResultRecord(QuestTargetType.GOBLIN, AbilityType.COMBAT, 1));
        template.put(EntityType.SKELETON, new MappingResultRecord(QuestTargetType.ARCHER, AbilityType.COMBAT, 1));
        template.put(EntityType.SPIDER, new MappingResultRecord(QuestTargetType.SPIDER, AbilityType.COMBAT, 1));
    }

    public Optional<MappingResultRecord> resolve(EntityType entityType) {
        return  Optional.ofNullable(template.get(entityType));
    }
}
