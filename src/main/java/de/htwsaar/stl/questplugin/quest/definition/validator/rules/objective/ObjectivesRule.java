package de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the presence and basic configuration of quest objectives.
 *
 * <p>A quest must have at least one objective. Each objective must have
 * a title, a target and a positive amount.</p>
 */
@Component
public class ObjectivesRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final Quest quest = context.quest();
        final List<ValidationResult> errors = new ArrayList<>();

        final List<Objective> objectives = quest.getObjectives();

        check(errors,
                CollectionUtils.isEmpty(objectives),
                quest,
                ObjectiveValidationMessages.questHasNoObjectives()
        );

        if (CollectionUtils.isEmpty(objectives)) {
            return errors;
        }

        for (Objective objective : objectives) {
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

            check(errors,
                    objective.getTarget() == null,
                    quest,
                    ObjectiveValidationMessages.objectiveHasNoTarget(
                            objective.getKey()
                    )
            );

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
            final Quest quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}