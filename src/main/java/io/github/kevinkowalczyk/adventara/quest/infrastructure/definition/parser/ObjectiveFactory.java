package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.AreaConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Creates one validated, explicitly typed domain objective from raw YAML fields. */
@Component
public class ObjectiveFactory {

    public Objective create(ObjectiveConfig config) {
        return switch (config.getType()) {
            case BLOCK_BREAK -> block(config);
            case ENTITY_KILL -> new EntityKillObjective(ObjectiveKey.of(config.getKey()), config.getTitle(),
                    new EnemyKey(config.getTarget()), config.getAmount(),
                    Optional.ofNullable(config.getArea()).map(this::mapArea));
            case DISCOVER_STRUCTURE -> new StructureObjective(ObjectiveKey.of(config.getKey()), config.getTitle(),
                    StructureType.valueOf(config.getTarget()), config.getAmount());
            case DELIVERY -> new DeliveryObjective(ObjectiveKey.of(config.getKey()), config.getTitle(),
                    NpcId.of(config.getNpc()), config.getItem(), config.getAmount());
        };
    }

    /** Selects exact identity or tag membership after their mutually exclusive validation. */
    private Objective block(ObjectiveConfig config) {
        if (config.getTag() != null) {
            return new BlockTagObjective(ObjectiveKey.of(config.getKey()), config.getTitle(),
                    new BlockTagKey(config.getTag()), config.getAmount());
        }
        return new BlockObjective(ObjectiveKey.of(config.getKey()), config.getTitle(),
                new BlockKey(config.getTarget()), config.getAmount());
    }

    /** Copies validated horizontal area data into an immutable domain restriction. */
    private QuestArea mapArea(AreaConfig area) {
        return new QuestArea(area.getWorld(), area.getCenter().getX(), area.getCenter().getZ(),
                area.getRadius(), Optional.ofNullable(area.getDisplayName()));
    }
}
