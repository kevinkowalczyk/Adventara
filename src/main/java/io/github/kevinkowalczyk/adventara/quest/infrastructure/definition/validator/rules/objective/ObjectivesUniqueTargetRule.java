package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Rejects duplicate unrestricted targets within one quest. Area-scoped kill objectives and deliveries may
 * repeat a target because each carries its own area or item; {@code VISIT_LOCATION} rejects duplicate areas
 * and {@code TALK_TO_NPC} rejects duplicate NPCs.
 */
@Component
public class ObjectivesUniqueTargetRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        var objectives = context.quest().getObjectives();
        if (objectives == null) {
            return;
        }
        problems.eachEntry("objectives", objectives, (path, key, objective) -> {
            if (!isUnrestricted(objective)) {
                return;
            }
            TargetIdentity identity = identity(objective);
            long occurrences = objectives.values().stream()
                    .filter(Objects::nonNull)
                    .filter(ObjectivesUniqueTargetRule::isUnrestricted)
                    .filter(other -> identity.equals(identity(other)))
                    .count();
            problems.check(occurrences == 1, path + "." + identity.field(),
                    "is used by more than one objective: " + identity.value());
        });
    }

    private static boolean isUnrestricted(ObjectiveConfig objective) {
        if (objective.getType() == ObjectiveType.DELIVERY) {
            return false;
        }
        if (objective.getType() == ObjectiveType.VISIT_LOCATION) {
            return objective.getArea() != null;
        }
        if (objective.getType() == ObjectiveType.TALK_TO_NPC) {
            return objective.getNpc() != null;
        }
        if (objective.getArea() != null) {
            return false;
        }
        if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER) {
            return objective.getEncounter() != null;
        }
        if (objective.getType() == ObjectiveType.CRAFT_ITEM) {
            return objective.getItem() != null;
        }
        return objective.getTarget() != null || objective.getTag() != null;
    }

    /** Separates actions and distinguishes exact keys from tag membership. */
    private static TargetIdentity identity(ObjectiveConfig objective) {
        if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER) {
            return new TargetIdentity(objective.getType(), null, null, objective.getEncounter(), null, null, null);
        }
        if (objective.getType() == ObjectiveType.CRAFT_ITEM) {
            return new TargetIdentity(objective.getType(), null, null, null, objective.getItem(), null, null);
        }
        if (objective.getType() == ObjectiveType.VISIT_LOCATION) {
            return new TargetIdentity(objective.getType(), null, null, null, null, objective.getArea(), null);
        }
        if (objective.getType() == ObjectiveType.TALK_TO_NPC) {
            return new TargetIdentity(objective.getType(), null, null, null, null, null, objective.getNpc());
        }
        return new TargetIdentity(
                objective.getType(), objective.getTarget(), objective.getTag(), null, null, null, null);
    }

    private record TargetIdentity(
            ObjectiveType type, String target, String tag, String encounter, String item, String area, String npc) {

        String field() {
            if (encounter != null) {
                return "encounter";
            }
            if (item != null) {
                return "item";
            }
            if (area != null) {
                return "area";
            }
            if (npc != null) {
                return "npc";
            }
            return target != null ? "target" : "tag";
        }

        String value() {
            if (encounter != null) {
                return encounter;
            }
            if (item != null) {
                return item;
            }
            if (area != null) {
                return area;
            }
            if (npc != null) {
                return npc;
            }
            return target != null ? target : tag;
        }
    }
}
