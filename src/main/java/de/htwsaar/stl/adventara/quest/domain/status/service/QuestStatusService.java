package de.htwsaar.stl.adventara.quest.domain.status.service;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface QuestStatusService {

    boolean isActive(UUID player, String questKey);

    Map<String, QuestStatus> getAllFor(UUID playerId);

    /** Get Quest status
     *
     * @param player player to look for
     * @param quest quest to look for
     * @return Status matching player and quest.
     */
    QuestStatus getQuestStatus(UUID player, String quest);

    /** All Quests with given Status
     *
     * @param player player to look for
     * @param questStatus status to filter for
     * @return Set of all Quest Names with given Status
     */
    Set<String> getQuestsWithStatus(UUID player, QuestStatus questStatus);

    /** Update Status
     *
     * @param player player to update
     * @param questName quest to update
     * @param questStatus new status of the quest
     */
    void updateStatus(UUID player, String questName, QuestStatus questStatus);

    /** Add missing Quests to database
     *
     * @param player
     * @param quests quests to add
     */
    void addMissingQuests(UUID player, Collection<Quest> quests);

    /** Find missing Quests for player
     *
     * @param player
     * @return collection of all missing Quests
     */
    Collection<Quest> findMissingQuests(UUID player);

    /** Clear cache AND database
     *
     */
    void empty();
}