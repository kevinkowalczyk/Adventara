package de.htwsaar.stl.questplugin.service.quest;

import de.htwsaar.stl.questplugin.quests.model.Quest;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface QuestService {

    /** Get all Quests
     *
     * @return all Quests with their name as the key.
     */
    Map<String, Quest> getAllQuests();

    /** Returns Quest with given Name
     *
     * @param name name of the Quest
     * @return found Quest
     */
    Quest getQuest(String name);

    /** Get requirements of a Quest by its name
     *
     * @param questName name of the Quest
     * @return Collection of Requirements
     */
    Collection<String> getRequirements(String questName);

}
