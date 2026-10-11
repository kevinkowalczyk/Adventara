package de.htwsaar.stl.adventara.quest.infrastructure.status.database;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;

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

    /** Insert all given Quests (LOCKED) to the given player uuid
     *
     * @param player uuid of player
     * @param quests all quests to be added
     */
    void insertQuestStatuses(UUID player, Collection<Quest> quests);

    /** Get Status of current Quest
     *
     * @param player to search for
     * @param questKey stable external key of the quest
     * @return QuestStatus
     */
    QuestStatus getQuestStatus(UUID player, String questKey);

    /** Deletes all QuestStatuses
     *
     */
    void clearAllQuestStatuses();

    /** Get Status of all quests of a player
     *
     * @param player to search for
     * @return Set with all Quests with their status
     */
    Set<QuestStatusSqlRecord> getQuestStatuses(UUID player);

}
