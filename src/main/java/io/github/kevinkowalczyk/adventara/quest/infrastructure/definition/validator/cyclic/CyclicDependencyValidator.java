package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.cyclic;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;

import java.util.List;

public interface CyclicDependencyValidator {

    /** Checks configured quest prerequisites for cyclic dependencies.
     *
     * @param quests List of all loaded Quests.
     * @return boolean true if the List of quests has no cyclic dependencies.
     */
    boolean validateNoCyclicDependencies(final List<QuestConfig> quests);

}
