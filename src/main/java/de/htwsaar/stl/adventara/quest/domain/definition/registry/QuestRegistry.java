package de.htwsaar.stl.adventara.quest.domain.definition.registry;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;

import java.util.List;

public interface QuestRegistry {

    /** Loads quests and validates them. Errors when a quest couldn't be successfully validated.
     *
     * @return List of validated Quests.
     */
    List<Quest> loadValidatedQuests();

}