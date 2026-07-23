package de.htwsaar.stl.questplugin.quest.definition.registry;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.util.List;

public interface QuestRegistry {

    /** Loads quests and validates them. Errors when a quest couldn't be successfully validated.
     *
     * @return List of validated Quests.
     */
    List<Quest> loadValidatedQuests();

}