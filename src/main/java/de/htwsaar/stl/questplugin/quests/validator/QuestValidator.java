package de.htwsaar.stl.questplugin.quests.validator;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import org.springframework.stereotype.Repository;

import java.util.List;

public interface QuestValidator {

    /** Validates given list of Quests.
     *
     * @param quests List of all loaded Quests.
     * @return List of Errors.
     */
    List<QuestValidationError> validateAll(final List<Quest> quests);

}