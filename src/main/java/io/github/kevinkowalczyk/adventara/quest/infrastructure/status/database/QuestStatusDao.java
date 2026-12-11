package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.model.QuestStatusSqlRecord;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface QuestStatusDao extends QuestStatusRepository {

    /** Saves Player progress
     *
     * @param player to update
     * @param statuses to update
     */
    void savePlayer(UUID player, Map<QuestId, QuestStatus> statuses);

    /** Get Status of current Quest
     *
     * @param player to search for
     * @param questId stable external key of the quest
     * @return QuestStatus
     */
    QuestStatus getQuestStatus(UUID player, QuestId questId);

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
