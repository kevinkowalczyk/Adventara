package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;

import java.util.List;

/**
 * Defines a single validation rule for quests.
 *
 * <p>Each rule is responsible for one specific aspect of quest validation
 * and may report one or more validation errors.</p>
 */
public interface QuestValidationRule {

    /**
     * Validates the current quest against this rule.
     *
     * @param context the validation context containing the current quest
     *                and shared validation data
     * @return all validation errors found by this rule
     */
    List<ValidationResult> validate(QuestValidationContext context);

}