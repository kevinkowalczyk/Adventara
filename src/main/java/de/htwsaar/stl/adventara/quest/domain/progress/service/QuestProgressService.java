package de.htwsaar.stl.adventara.quest.domain.progress.service;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestProgressService {

    int currentProgress(UUID player, String questKey, String objectiveKey);

    void addObjectiveProgress(UUID player, String questKey, String objectiveKey, int amount);

    void deleteProgress(UUID player, String questKey);

    /**
     * Creates a progress tracker for the given quest.
     *
     * @param player    uuid of player
     * @param questKey key of quest
     */
    void createProgress(UUID player, String questKey);

    /**
     * Gets the progress tracker of a quest.
     *
     * @param player    to search for
     * @param questKey key of quest
     * @return quest progress tracker
     */
    Optional<QuestProgress> getTracker(UUID player, String questKey);

    /**
     * Gets the progress values of a quest.
     *
     * @param player    to search for
     * @param questKey key of quest
     * @return map with all progress values
     */
    Map<String, Integer> getProgress(UUID player, String questKey);

    /**
     * Gets all quest progress trackers of a player.
     *
     * @param player to search for
     * @return map with all quest progress trackers
     */
    Map<String, QuestProgress> getQuestProgress(UUID player);

    /**
     *  Returns {@code true} if the specified objective of the quest is completed,
     *  {@code false} otherwise.
     */
    boolean isCompleted(UUID player, String questKey, String objectiveKey);

    /**
     * Completes one objective immediately and publishes the same progress,
     * milestone and quest-ready events as regular incremental progress.
     * Missing quests, objectives or progress trackers are ignored.
     */
    void completeObjective(UUID player, String questKey, String objectiveKey);

    /**
     * Updates unrestricted objectives for matching quests. Area-scoped objectives
     * require a kill event with its death position and are skipped by this method.
     *
     * @param player to update
     * @param target quest target type to handle
     */
    void handleProgress(UUID player, QuestTargetType target);

    /**
     * Applies one attributed kill to each matching objective in the player's tracked quests.
     * Objectives with an area use the enemy's death position; unscoped objectives match by target.
     *
     * @param player the player credited with the kill
     * @param target the mapped enemy target type
     * @param deathPosition the enemy's world and horizontal position at death
     */
    void handleEntityKill(UUID player, QuestTargetType target, WorldPosition deathPosition);
}
