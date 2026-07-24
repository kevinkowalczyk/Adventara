package de.htwsaar.stl.questplugin.quest.definition.validator.rules;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationError;
import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;

public interface QuestValidationRule {

    /** Logic for Validation Rules.
     *
     * @param quest Quest to be validated.
     * @param allQuests List of all Quests.
     * @return List of all Validation Errors inside given Quest.
     */

    List<QuestValidationError> validate(final Quest quest, final List<Quest> allQuests);

}