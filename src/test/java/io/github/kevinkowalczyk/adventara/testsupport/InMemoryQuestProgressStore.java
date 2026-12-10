package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Map-backed progress store that records dirty players and removed trackers. */
public final class InMemoryQuestProgressStore implements QuestProgressStore {

    private final Map<UUID, Map<QuestId, QuestProgress>> progress = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();
    private final Map<UUID, Set<QuestId>> pendingRemovals = new HashMap<>();

    @Override
    public Optional<QuestProgress> get(UUID player, QuestId questId) {
        return Optional.ofNullable(progress.getOrDefault(player, Map.of()).get(questId));
    }

    @Override
    public PlayerQuestProgress getAll(UUID player) {
        return new PlayerQuestProgress(player, progress.getOrDefault(player, Map.of()));
    }

    @Override
    public void put(UUID player, QuestId questId, QuestProgress questProgress) {
        progress.computeIfAbsent(player, ignored -> new HashMap<>()).put(questId, questProgress);
        dirtyPlayers.add(player);
    }

    @Override
    public void removeProgress(UUID player, QuestId questId) {
        progress.getOrDefault(player, new HashMap<>()).remove(questId);
        pendingRemovals.computeIfAbsent(player, ignored -> new HashSet<>()).add(questId);
        dirtyPlayers.add(player);
    }

    /** @return quest keys whose persisted rows a real store would delete on the next save */
    public Set<QuestId> pendingRemovals(UUID player) {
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
