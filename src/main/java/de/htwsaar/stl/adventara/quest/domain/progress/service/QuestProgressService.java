package de.htwsaar.stl.adventara.quest.domain.progress.service;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestProgressService {

    /**
     * Reads the cached progress of one objective, returning zero when no tracker exists.
     *
     * @param player owner of the quest progress
     * @param questKey quest definition identity
     * @param objectiveKey objective identity within the quest
     * @return current objective count, or zero when absent
     */
    int currentProgress(UUID player, String questKey, String objectiveKey);

    /**
     * Adds positive progress to one tracked objective, capped at its required amount.
     *
     * @param player owner of the quest progress
     * @param questKey quest definition identity
     * @param objectiveKey objective identity within the quest
     * @param amount positive increment; non-positive amounts are ignored
     */
    void addObjectiveProgress(UUID player, String questKey, String objectiveKey, int amount);

    /**
     * Removes a quest tracker from cache and persistence.
     *
     * @param player owner of the quest progress
     * @param questKey quest definition identity to remove
     */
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
     * Checks whether one known objective has reached its required amount.
     *
     * @param player owner of the quest progress
     * @param questKey quest definition identity
     * @param objectiveKey objective identity within the quest
     * @return true for completed objectives; false for missing quests, objectives or trackers
     */
    boolean isCompleted(UUID player, String questKey, String objectiveKey);

    /**
     * Completes one objective immediately and publishes the same progress,
     * milestone and quest-ready events as regular incremental progress.
     * Missing quests, objectives or progress trackers are ignored.
     *
     * @param player owner of the quest progress
     * @param questKey quest definition identity
     * @param objectiveKey objective identity to complete
     */
    void completeObjective(UUID player, String questKey, String objectiveKey);

    /**
     * Applies a block snapshot to matching exact-key and tag objectives once each.
     *
     * @param player player credited with the block break
     * @param source immutable identity and tag membership captured before removal
     */
    void handleBlockBreak(UUID player, BlockSource source);

    /**
     * Applies a kill snapshot to matching enemy objectives and optional areas.
     *
     * @param player player credited with the kill
     * @param source immutable enemy identity captured at death
     * @param deathPosition enemy world and horizontal position at death
     */
    void handleEntityKill(UUID player, EnemyKey source, WorldPosition deathPosition);

    /**
     * Advances matching discovery objectives for one newly discovered structure.
     *
     * @param player player who discovered the structure
     * @param structure discovered platform-independent structure type
     */
    void handleStructureDiscovery(UUID player, StructureType structure);
}
