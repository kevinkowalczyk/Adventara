package de.htwsaar.stl.questplugin.quest.definition.loader;

import de.htwsaar.stl.questplugin.quest.model.Quest;

import java.io.IOException;
import java.util.List;

public interface QuestLoader {

    /** Loads a quest without validating it.
     *
     * @return List of Quests.
     * @throws IOException if resource isn't available
     */
    List<Quest> loadAll(List<String> resourceNames) throws IOException;

}