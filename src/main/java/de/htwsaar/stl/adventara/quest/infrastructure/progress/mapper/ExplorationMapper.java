package de.htwsaar.stl.adventara.quest.infrastructure.progress.mapper;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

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
