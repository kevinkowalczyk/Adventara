package de.htwsaar.stl.questplugin.database.quest.status;

import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;

import java.util.*;

public interface QuestStatusDao {

    /** Gets all missing Quests for a player.
     *
     * @param player to search for
     * @param questNames current names in a set
     * @return name of all missing Quests
     */
    Set<String> getMissingQuestNames(UUID player, Set<String> questNames);

    /** Insert all given QuestStatuses to the given player uuid
     *
     * @param player uuid of player
     * @param quests all quests to be added
     */
    void insertQuestStatuses(UUID player, Collection<Quest> quests);

    /** Get Status of current Quest
     *
     * @param player to search for
     * @param questName name of Quest to get Status
     * @return QuestStatus
     */
    QuestStatus getQuestStatus(UUID player, String questName);

    /** Deletes all QuestStatuses
     *
     */
    void clearAllQuestStatuses();
}
