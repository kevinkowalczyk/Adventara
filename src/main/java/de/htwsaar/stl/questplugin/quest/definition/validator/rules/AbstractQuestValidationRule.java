package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;

import java.util.List;

public abstract class AbstractQuestValidationRule implements QuestValidationRule {
    protected void check(final List<QuestValidationError> errors, final boolean invalid, final String questName, final String message) {
        if (invalid) {
            errors.add(new QuestValidationError(questName, message));
        }
    }
}