package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.Objects;
import org.springframework.stereotype.Component;

/**
 * Requires unique targets among the unrestricted objectives of a quest.
 *
 * <p>Objectives without a target are ignored by this rule and are handled by {@link ObjectivesRule}. Area-scoped
 * objectives are checked independently at runtime.</p>
 */
@Component
public class ObjectivesUniqueTargetRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        var objectives = context.quest().getObjectives();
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
            String field = fieldOf(objective);
            String value = valueOf(objective);
            problems.check(occurrences == 1, path + "." + field,
                    "is used by more than one objective: " + value);
        });
    }

    private static boolean isUnrestricted(ObjectiveConfig objective) {
        if (objective.getType() == ObjectiveType.DELIVERY || objective.getArea() != null) {
            return false;
        }
        if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER) {
            return objective.getEncounter() != null;
        }
        return objective.getTarget() != null || objective.getTag() != null;
    }

    private static String fieldOf(ObjectiveConfig objective) {
        if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER) {
            return "encounter";
        }
        return objective.getTarget() != null ? "target" : "tag";
    }

    private static String valueOf(ObjectiveConfig objective) {
        if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER) {
            return objective.getEncounter();
        }
        return objective.getTarget() != null ? objective.getTarget() : objective.getTag();
    }

    /** Separates actions and distinguishes exact keys from tag membership. */
    private static TargetIdentity identity(ObjectiveConfig objective) {
        return new TargetIdentity(
                objective.getType(), objective.getTarget(), objective.getTag(), objective.getEncounter());
    }

    private record TargetIdentity(ObjectiveType type, String target, String tag, String encounter) {
    }
}
