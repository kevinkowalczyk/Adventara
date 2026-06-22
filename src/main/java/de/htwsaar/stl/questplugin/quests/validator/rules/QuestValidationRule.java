package de.htwsaar.stl.questplugin.quests.validator.rules;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.validator.QuestValidationError;
import org.springframework.stereotype.Repository;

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