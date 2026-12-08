package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Snapshot-backed query for Bukkit presentation tests. */
public final class InMemoryQuestProgressQuery implements QuestProgressQuery {

    private final Map<UUID, Map<QuestId, Map<String, Integer>>> snapshots = new HashMap<>();

    public void put(UUID player, QuestId quest, Map<String, Integer> progress) {
        snapshots.computeIfAbsent(player, ignored -> new HashMap<>())
                .put(quest, Map.copyOf(progress));
    }

    @Override
    public int currentProgress(UUID player, QuestId quest, String objectiveKey) {
        return progressOf(player, quest).getOrDefault(objectiveKey, 0);
    }

    @Override
    public Map<String, Integer> progressOf(UUID player, QuestId quest) {
        return snapshots.getOrDefault(player, Map.of()).getOrDefault(quest, Map.of());
    }

    @Override
    public Map<QuestId, Map<String, Integer>> allProgressOf(UUID player) {
        return Map.copyOf(snapshots.getOrDefault(player, Map.of()));
    }
}
