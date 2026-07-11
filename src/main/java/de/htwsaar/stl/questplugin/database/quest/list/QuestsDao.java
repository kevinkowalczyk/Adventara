package de.htwsaar.stl.questplugin.database.quest.list;

import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface QuestsDao {

    /** Returns all Quests as a Map
     *
     * @return all Quests with Quest name as key
     */
    Map<String, Quest> getQuests();

    /** Get Quest by its name
     *
     * @param questName name of the quest
     * @return Quest associated with questName
     */
    Optional<Quest> getQuest(String questName);

    /** Get Requirements of a Quest
     *
     * @param questName name of the quest
     * @return Collection of Requirements
     */
    Collection<String> getRequirements(String questName);

    /** Get Objectives of a Quest
     *
     * @param questName name of the quest
     * @return Collection of Objectives
     */
    Collection<Objective> getObjectives(String questName);
}
