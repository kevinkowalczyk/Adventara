package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.NamespacedKeys;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.Area;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Creates one validated, explicitly typed domain objective from raw YAML fields. */
@Component
@RequiredArgsConstructor
public class ObjectiveFactory {

    private final AreaCatalog areas;

    public Objective create(String key, ObjectiveConfig config) {
        return switch (config.getType()) {
            case BLOCK_BREAK -> block(key, config);
            case ENTITY_KILL -> new EntityKillObjective(ObjectiveKey.of(key), config.getTitle(),
                    new EnemyKey(config.getTarget()), config.getAmount(),
                    Optional.ofNullable(config.getArea()).map(this::mapArea));
            case DISCOVER_STRUCTURE -> new StructureObjective(ObjectiveKey.of(key), config.getTitle(),
                    StructureType.valueOf(config.getTarget()), config.getAmount());
            case VISIT_LOCATION -> new VisitLocationObjective(ObjectiveKey.of(key), config.getTitle(),
                    mapArea(config.getArea()), config.getAmount());
            case TALK_TO_NPC -> new TalkToNpcObjective(ObjectiveKey.of(key), config.getTitle(),
                    NpcId.of(config.getNpc()), config.getAmount());
            case DELIVERY -> new DeliveryObjective(ObjectiveKey.of(key), config.getTitle(),
                    NpcId.of(config.getNpc()), NamespacedKeys.unqualified(config.getItem()), config.getAmount());
            case COMPLETE_ENCOUNTER -> new EncounterObjective(ObjectiveKey.of(key), config.getTitle(),
                    EncounterId.of(config.getEncounter()), config.getAmount());
            case CRAFT_ITEM -> new CraftItemObjective(ObjectiveKey.of(key), config.getTitle(),
                    new ItemKey(config.getItem()), config.getAmount());
        };
    }

    /** Selects exact identity or tag membership after their mutually exclusive validation. */
    private Objective block(String key, ObjectiveConfig config) {
        if (config.getTag() != null) {
            return new BlockTagObjective(ObjectiveKey.of(key), config.getTitle(),
                    new BlockTagKey(config.getTag()), config.getAmount());
        }
        return new BlockObjective(ObjectiveKey.of(key), config.getTitle(),
                new BlockKey(config.getTarget()), config.getAmount());
    }

    /** Copies the referenced area into an immutable domain restriction. */
    private QuestArea mapArea(String id) {
        Area area = areas.get(id);
        return new QuestArea(area.world(), area.centerX(), area.centerZ(), area.radius(), area.name());
    }
}
