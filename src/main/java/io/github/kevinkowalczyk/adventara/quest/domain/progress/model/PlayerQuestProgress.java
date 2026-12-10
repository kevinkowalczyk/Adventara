package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Snapshot of one player's quest progress trackers, indexed by quest. The map is copied, the
 * trackers are not: a record built from the cache holds the live trackers the cache holds.
 */
public record PlayerQuestProgress(UUID player, Map<QuestId, QuestProgress> quests) {

    public PlayerQuestProgress {
        Objects.requireNonNull(player, "player");
        quests = Map.copyOf(quests);
    }

    public static PlayerQuestProgress empty(UUID player) {
        return new PlayerQuestProgress(player, Map.of());
    }

    public Optional<QuestProgress> find(QuestId questId) {
        return Optional.ofNullable(quests.get(questId));
    }

    /** @return the current count of one objective, or zero when the quest or objective is not tracked */
    public int amountOf(QuestId questId, ObjectiveKey objectiveKey) {
        return find(questId).map(progress -> progress.getProgress(objectiveKey)).orElse(0);
    }

    /** @return immutable objective counts of one quest, empty when the quest is not tracked */
    public Map<ObjectiveKey, Integer> amountsOf(QuestId questId) {
        return find(questId).map(QuestProgress::asMap).orElse(Map.of());
    }

    public boolean isEmpty() {
        return quests.isEmpty();
    }
}
