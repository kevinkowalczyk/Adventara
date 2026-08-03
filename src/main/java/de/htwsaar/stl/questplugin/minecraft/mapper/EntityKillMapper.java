package de.htwsaar.stl.questplugin.minecraft.mapper;

import com.google.common.eventbus.EventBus;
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

    private final EventBus eventBus;
    private final Map<EntityType, QuestTargetType> template = new EnumMap<>(EntityType.class);

    @PostConstruct
    public void init() {
        template.put(EntityType.ZOMBIE, QuestTargetType.GOBLIN);
        template.put(EntityType.SKELETON, QuestTargetType.ARCHER);
        template.put(EntityType.SPIDER, QuestTargetType.SPIDER);
    }

    public Optional<QuestTargetType> map(EntityType entityType) {
        return Optional.ofNullable(template.get(entityType));
    }
}
