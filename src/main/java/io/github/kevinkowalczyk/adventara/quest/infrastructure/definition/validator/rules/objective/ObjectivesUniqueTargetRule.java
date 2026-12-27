package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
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
        List<ObjectiveConfig> objectives = context.quest().getObjectives();
        problems.each("objectives", objectives, (path, objective) -> {
            if (!isUnrestricted(objective)) {
                return;
            }
            TargetIdentity identity = identity(objective);
            long occurrences = objectives.stream()
                    .filter(Objects::nonNull)
                    .filter(ObjectivesUniqueTargetRule::isUnrestricted)
                    .filter(other -> identity.equals(identity(other)))
                    .count();
            boolean hasTarget = objective.getTarget() != null;
            problems.check(occurrences == 1, path + (hasTarget ? ".target" : ".tag"),
                    "is used by more than one objective: " + (hasTarget ? objective.getTarget() : objective.getTag()));
        });
    }

    private static boolean isUnrestricted(ObjectiveConfig objective) {
        return objective.getType() != ObjectiveType.DELIVERY && objective.getArea() == null
                && (objective.getTarget() != null || objective.getTag() != null);
    }

    /** Separates actions and distinguishes exact keys from tag membership. */
    private static TargetIdentity identity(ObjectiveConfig objective) {
        return new TargetIdentity(objective.getType(), objective.getTarget(), objective.getTag());
    }

    private record TargetIdentity(ObjectiveType type, String target, String tag) {
    }
}
