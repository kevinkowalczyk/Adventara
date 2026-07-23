package de.htwsaar.stl.questplugin.progress.database;

import de.htwsaar.stl.questplugin.progress.model.QuestProgressTracker;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestProgressDao {

    /** Loads QuestProgresses for given Player
     *
     * @param player Player to look for
     * @return all Quest names with its QuestProgress
     */
    Map<String, QuestProgressTracker> getActiveQuestProgress(UUID player);


    /** Get QuestProgress for given Quest and Player.
     *
     * @param player Player to look for
     * @param questName to look for
     * @return QuestProgress
     */
    Optional<QuestProgressTracker> getQuestProgress(UUID player, String questName);


    /** Saves the QuestProgress in Database.
     *
     * @param player Player to save
     * @param questName Quest name to save
     * @param tracker QuestProgress to save
     */
    void saveQuestProgress(UUID player, String questName, QuestProgressTracker tracker);
}
