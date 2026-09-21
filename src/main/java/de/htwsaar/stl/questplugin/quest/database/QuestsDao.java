package de.htwsaar.stl.questplugin.quest.database;

import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface QuestsDao {

    List<Quest> getQuestsForNpc(String npcId);

    Map<String, Quest> playableQuests();

    /** Returns all Quests as a Map
     *
     * @return all quests indexed by their stable quest key
     */
    Map<String, Quest> getQuests();

    /** Get a quest by its stable key.
     *
     * @param questKey stable key of the quest
     * @return quest associated with {@code questKey}
     */
    Optional<Quest> getQuest(String questKey);

    /** Get Requirements of a Quest
     *
     * @param questKey stable key of the quest
     * @return Collection of Requirements
     */
    Collection<Requirement> getRequirements(String questKey);

    /** Get Objectives of a Quest
     *
     * @param questKey stable key of the quest
     * @return Collection of Objectives
     */
    Collection<Objective> getObjectives(String questKey);

    Map<String, Quest> deprecatedQuests();
}
