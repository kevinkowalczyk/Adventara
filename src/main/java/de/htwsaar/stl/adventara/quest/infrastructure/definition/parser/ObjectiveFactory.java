package de.htwsaar.stl.adventara.quest.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockTagKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.AreaConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Creates one validated, explicitly typed domain objective from raw YAML fields. */
@Component
public class ObjectiveFactory {

    public Objective create(ObjectiveConfig config) {
        return switch (config.getType()) {
            case BLOCK_BREAK -> block(config);
            case ENTITY_KILL -> new EntityKillObjective(config.getKey(), config.getTitle(),
                    new EnemyKey(config.getTarget()), config.getAmount(),
                    Optional.ofNullable(config.getArea()).map(this::mapArea));
            case DISCOVER_STRUCTURE -> new StructureObjective(config.getKey(), config.getTitle(),
                    StructureType.valueOf(config.getTarget()), config.getAmount());
            case DELIVERY -> new DeliveryObjective(config.getKey(), config.getTitle(),
                    config.getNpc(), config.getItem(), config.getAmount());
        };
    }

    /** Selects exact identity or tag membership after their mutually exclusive validation. */
    private Objective block(ObjectiveConfig config) {
        if (config.getTag() != null) {
            return new BlockTagObjective(config.getKey(), config.getTitle(),
                    new BlockTagKey(config.getTag()), config.getAmount());
        }
        return new BlockObjective(config.getKey(), config.getTitle(),
                new BlockKey(config.getTarget()), config.getAmount());
    }

    /** Copies validated horizontal area data into an immutable domain restriction. */
    private QuestArea mapArea(AreaConfig area) {
        return new QuestArea(area.getWorld(), area.getCenter().getX(), area.getCenter().getZ(),
                area.getRadius(), Optional.ofNullable(area.getDisplayName()));
    }
}
