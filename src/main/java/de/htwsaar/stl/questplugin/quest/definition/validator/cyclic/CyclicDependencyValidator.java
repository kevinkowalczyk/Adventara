package de.htwsaar.stl.questplugin.quest.definition.validator.cyclic;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;

public interface CyclicDependencyValidator {

    /** Checks a given list of Quests for cyclic dependencies.
     *
     * @param quests List of all loaded Quests.
     * @return boolean true if the List of quests has no cyclic dependencies.
     */
    boolean validateNoCyclicDependencies(final List<Quest> quests);

}
