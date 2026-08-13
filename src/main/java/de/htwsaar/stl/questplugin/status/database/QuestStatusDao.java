package de.htwsaar.stl.questplugin.status.database;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.database.model.QuestStatusSqlRecord;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface QuestStatusDao {

    /** Saves Player progress
     *
     * @param player to update
     * @param statuses to update
     */
    void savePlayer(UUID player, Map<String, QuestStatus> statuses);

    /** Gets all missing Quests for a player.
     *
     * @param player to search for
     * @param questNames current names in a set
     * @return name of all missing Quests
     */
    Set<String> getMissingQuestNames(UUID player, Set<String> questNames);

    /** Insert all given Quests (LOCKED) to the given player uuid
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

    /** Set Status of specific quest of a player
     *
     * @param player to set
     * @param questName name of Quest to set Status
     * @param questStatus status quest is set to
     */
    void setQuestStatus(UUID player, String questName, QuestStatus questStatus);

    /** Get Status of all quests of a player
     *
     * @param player to search for
     * @return Set with all Quests with their status
     */
    Set<QuestStatusSqlRecord> getQuestStatuses(UUID player);

    /** Get all quests of a player with a specified status
     *
     * @param player to search for
     * @param questStatus quest status to select
     * @return Set with all Quests of the player with the specified status
     */
    Set<String> getQuestWithStatus(UUID player, QuestStatus questStatus);
}
