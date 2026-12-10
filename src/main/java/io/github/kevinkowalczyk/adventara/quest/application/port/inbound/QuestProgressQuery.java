package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Map;
import java.util.UUID;

/**
 * Reads objective progress of tracked (active) quests. Results are immutable snapshots; callers
 * never receive the live tracker. Synchronous and safe from any thread.
 */
public interface QuestProgressQuery {

    /** @return current objective count, or zero when the quest or objective is not tracked */
    int currentProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey);

    /** @return objective counts of one tracked quest, or an empty map when it is not tracked */
    Map<ObjectiveKey, Integer> progressOf(UUID player, QuestId questId);

    /** @return objective counts of every tracked quest of the player, indexed by quest key */
    Map<QuestId, Map<ObjectiveKey, Integer>> allProgressOf(UUID player);
}
