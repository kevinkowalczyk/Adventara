package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/** Requires unique objective keys within a quest. {@link ObjectivesRule} reports a missing key. */
@Component
public class ObjectivesUniqueKeyRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        List<ObjectiveConfig> objectives = context.quest().getObjectives();
        problems.each("objectives", objectives, (path, objective) -> {
            String key = objective.getKey();
            if (StringUtils.isNotBlank(key)) {
                long occurrences = objectives.stream()
                        .filter(Objects::nonNull)
                        .filter(other -> key.equals(other.getKey()))
                        .count();
                problems.check(occurrences == 1, path + ".key", "is used by more than one objective: " + key);
            }
        });
    }
}
