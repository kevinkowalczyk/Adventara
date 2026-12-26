package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/** A delivery must go to a configured NPC. {@link ObjectivesRule} reports a delivery without any NPC. */
@Component
public class DeliveryNpcRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(QuestValidationContext context) {
        List<ObjectiveConfig> objectives = context.quest().getObjectives();
        if (objectives == null) {
            return List.of();
        }
        return objectives.stream()
                .filter(Objects::nonNull)
                .filter(objective -> objective.getType() == ObjectiveType.DELIVERY)
                .filter(objective -> StringUtils.isNotBlank(objective.getNpc()))
                .filter(objective -> !context.npcIds().contains(objective.getNpc()))
                .map(objective -> new ValidationResult(context.quest().getName(),
                        ObjectiveValidationMessages.deliveryNpcDoesNotExist(objective.getKey(), objective.getNpc())))
                .toList();
    }
}
