package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.application.port.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Map-backed progress store that records dirty players and removed trackers. */
public final class InMemoryQuestProgressStore implements QuestProgressStore {

    private final Map<UUID, Map<String, QuestProgress>> progress = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();
    private final Map<UUID, Set<String>> pendingRemovals = new HashMap<>();

    @Override
    public Optional<QuestProgress> get(UUID player, String questKey) {
        return Optional.ofNullable(progress.getOrDefault(player, Map.of()).get(questKey));
    }

    @Override
    public Map<String, QuestProgress> getAll(UUID player) {
        return Map.copyOf(progress.getOrDefault(player, Map.of()));
    }

    @Override
    public void put(UUID player, String questKey, QuestProgress questProgress) {
        progress.computeIfAbsent(player, ignored -> new HashMap<>()).put(questKey, questProgress);
        dirtyPlayers.add(player);
    }

    @Override
    public void removeProgress(UUID player, String questKey) {
        progress.getOrDefault(player, new HashMap<>()).remove(questKey);
        pendingRemovals.computeIfAbsent(player, ignored -> new HashSet<>()).add(questKey);
        dirtyPlayers.add(player);
    }

    /** @return quest keys whose persisted rows a real store would delete on the next save */
    public Set<String> pendingRemovals(UUID player) {
        return Set.copyOf(pendingRemovals.getOrDefault(player, Set.of()));
    }

    @Override
    public void markDirty(UUID player) {
        dirtyPlayers.add(player);
    }

    public boolean isDirty(UUID player) {
        return dirtyPlayers.contains(player);
    }
}
