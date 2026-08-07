package de.htwsaar.stl.questplugin.progress.service;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Map;
import java.util.UUID;

public interface QuestProgressService {

    void deleteProgress(UUID player, String questName);

    /**
     * Creates a progress tracker for the given quest.
     *
     * @param player    uuid of player
     * @param questName name of quest
     */
    void createProgress(UUID player, String questName);

    /**
     * Gets the progress tracker of a quest.
     *
     * @param player    to search for
     * @param questName name of quest
     * @return quest progress tracker
     */
    QuestProgress getTracker(UUID player, String questName);

    /**
     * Gets the progress values of a quest.
     *
     * @param player    to search for
     * @param questName name of quest
     * @return map with all progress values
     */
    Map<String, Integer> getProgress(UUID player, String questName);

    /**
     * Gets all quest progress trackers of a player.
     *
     * @param player to search for
     * @return map with all quest progress trackers
     */
    Map<String, QuestProgress> getQuestProgress(UUID player);

    /**
     * Updates the progress for matching quests.
     *
     * @param player to update
     * @param target quest target type to handle
     */
    void handleProgress(UUID player, QuestTargetType target);

    /**
     * Saves all quest progress.
     *
     */
    void saveAll();

    /**
     * Saves and removes all progress of a player.
     *
     * @param player uuid of player
     */
    void removePlayerAndSave(UUID player);

    /**
     * Loads all quest progress of a player.
     *
     * @param player uuid of player
     */
    void loadPlayer(UUID player);
}
