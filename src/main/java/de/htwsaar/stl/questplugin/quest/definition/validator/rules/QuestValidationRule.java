package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;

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