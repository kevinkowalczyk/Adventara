package de.htwsaar.stl.questplugin.status.service;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface QuestStatusService {

    /** Save all Statuses from Player onto database
     *
     */
    void saveAll();

    /** Removes player from Cache and saves onto database
     *
     * @param player
     */
    void removePlayerAndSave(UUID player);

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

    /** Load players from database into cache
     *
     * @param player player to load
     */
    void loadPlayer(UUID player);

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