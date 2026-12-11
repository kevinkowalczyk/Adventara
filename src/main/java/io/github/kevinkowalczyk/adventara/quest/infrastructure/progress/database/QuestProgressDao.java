package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.ProgressSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface QuestProgressDao {

    /** Loads QuestProgresses for given Player, does NOT load progress for quests that are deprecated
     *
     * @param player Player to look for
     * @return snapshot of all stable quest keys with their progress, empty when none are stored
     */
    PlayerQuestProgress getActiveQuestProgress(UUID player);


    /** Get QuestProgress for given Quest and Player.
     *
     * @param player Player to look for
     * @param questId stable external key of a quest to look for
     * @return QuestProgress
     */
    Optional<QuestProgress> getQuestProgress(UUID player, QuestId questId);


    /** Saves the QuestProgress in Database, if the quest is deprecated progress is NOT being saved.
     *
     * @param player Player to save
     * @param questId stable external key of a quest to look for
     * @param snapshot QuestProgress to save
     */
    void saveQuestProgress(UUID player, QuestId questId, ProgressSnapshot snapshot);

    /** Deletes Progress in Database
     *
     * @param player
     * @param questId stable external key of a quest that should be deleted
     */
    void removeProgress(UUID player, QuestId questId);

    /** Deletes every stored progress row of the player whose quest is not in {@code keep}.
     *
     * @param player Player whose rows are deleted; an unknown player is ignored
     * @param keep stable keys of the quests whose rows stay; empty deletes all rows of the player
     */
    void removeProgressExcept(UUID player, Set<QuestId> keep);
}
