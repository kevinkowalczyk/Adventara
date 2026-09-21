package de.htwsaar.stl.questplugin.progress.mapper;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

/** Maps Bukkit-independent structure types to quest objective targets. */
@Component
public class ExplorationMapper {

    private final Map<StructureType, QuestTargetType> template = new EnumMap<>(StructureType.class);

    public ExplorationMapper() {
        template.put(StructureType.ANCIENT_CITY, QuestTargetType.ANCIENT_CITY);
        template.put(StructureType.VILLAGE, QuestTargetType.VILLAGE);
    }

    public Optional<QuestTargetType> getTargetType(StructureType structureType) {
        return Optional.ofNullable(template.get(structureType));
    }

}
