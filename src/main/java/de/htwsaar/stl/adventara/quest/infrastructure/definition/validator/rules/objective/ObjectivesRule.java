package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective;

import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.ValidationResult;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the presence and basic configuration of quest objectives.
 *
 * <p>A quest must have at least one objective. Each objective must have
 * a title and a positive amount. Progress objectives require a target;
 * delivery objectives require an NPC and an item.</p>
 */
@Component
public class ObjectivesRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<ValidationResult> errors = new ArrayList<>();

        final List<ObjectiveConfig> objectives = quest.getObjectives();

        check(errors,
                CollectionUtils.isEmpty(objectives),
                quest,
                ObjectiveValidationMessages.questHasNoObjectives()
        );

        if (CollectionUtils.isEmpty(objectives)) {
            return errors;
        }

        for (ObjectiveConfig objective : objectives) {
            check(errors,
                    StringUtils.isEmpty(objective.getKey()),
                    quest,
                    ObjectiveValidationMessages.objectiveHasNoKey()
            );

            check(errors,
                    StringUtils.isEmpty(objective.getTitle()),
                    quest,
                    ObjectiveValidationMessages.objectiveHasNoTitle()
            );

            if (objective.getType() == ObjectiveType.DELIVERY) {
                check(errors, StringUtils.isBlank(objective.getNpc()), quest,
                        ObjectiveValidationMessages.deliveryHasNoNpc(objective.getKey()));
                check(errors, StringUtils.isBlank(objective.getItem()), quest,
                        ObjectiveValidationMessages.deliveryHasNoItem(objective.getKey()));
            } else {
                check(errors, objective.getTarget() == null, quest,
                        ObjectiveValidationMessages.objectiveHasNoTarget(objective.getKey()));
                check(errors, objective.getNpc() != null, quest,
                        ObjectiveValidationMessages.objectiveHasUnexpectedField(objective.getKey(), "npc"));
                check(errors, objective.getItem() != null, quest,
                        ObjectiveValidationMessages.objectiveHasUnexpectedField(objective.getKey(), "item"));
            }

            check(errors,
                    objective.getAmount() < 1,
                    quest,
                    ObjectiveValidationMessages
                            .objectiveAmountMustBeGreaterThanZero(
                                    objective.getKey()
                            )
            );
        }

        return errors;
    }

    private void check(
            final List<ValidationResult> errors,
            final boolean invalid,
            final QuestConfig quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}
