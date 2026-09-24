package de.htwsaar.stl.questplugin.quest.definition.validator.cyclic;

import de.htwsaar.stl.questplugin.quest.definition.config.QuestConfig;

import java.util.List;

public interface CyclicDependencyValidator {

    /** Checks configured quest prerequisites for cyclic dependencies.
     *
     * @param quests List of all loaded Quests.
     * @return boolean true if the List of quests has no cyclic dependencies.
     */
    boolean validateNoCyclicDependencies(final List<QuestConfig> quests);

}
