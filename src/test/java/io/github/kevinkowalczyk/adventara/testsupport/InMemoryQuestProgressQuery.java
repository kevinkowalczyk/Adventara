package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Snapshot-backed query for Bukkit presentation tests. */
public final class InMemoryQuestProgressQuery implements QuestProgressQuery {

    private final Map<UUID, Map<QuestId, Map<ObjectiveKey, Integer>>> snapshots = new HashMap<>();

    /** Test setup takes raw YAML-style keys; they are converted to {@link ObjectiveKey} here. */
    public void put(UUID player, QuestId quest, Map<String, Integer> progress) {
        Map<ObjectiveKey, Integer> keyed = progress.entrySet().stream()
                .collect(Collectors.toMap(e -> ObjectiveKey.of(e.getKey()), Map.Entry::getValue));
        snapshots.computeIfAbsent(player, ignored -> new HashMap<>())
                .put(quest, Map.copyOf(keyed));
    }

    @Override
    public int currentProgress(UUID player, QuestId quest, ObjectiveKey objectiveKey) {
        return progressOf(player, quest).getOrDefault(objectiveKey, 0);
    }

    @Override
    public Map<ObjectiveKey, Integer> progressOf(UUID player, QuestId quest) {
        return snapshots.getOrDefault(player, Map.of()).getOrDefault(quest, Map.of());
    }

    @Override
    public PlayerQuestProgress allProgressOf(UUID player) {
        Map<QuestId, QuestProgress> quests = snapshots.getOrDefault(player, Map.of()).entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> new QuestProgress(entry.getValue(), Map.of())));
        return new PlayerQuestProgress(player, quests);
    }
}
