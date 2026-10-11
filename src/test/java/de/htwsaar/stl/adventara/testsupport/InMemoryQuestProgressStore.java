package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.quest.application.port.QuestProgressStore;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Map-backed progress store that records which players were marked dirty. */
public final class InMemoryQuestProgressStore implements QuestProgressStore {

    private final Map<UUID, Map<String, QuestProgress>> progress = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();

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
    }

    @Override
    public void markDirty(UUID player) {
        dirtyPlayers.add(player);
    }

    public boolean isDirty(UUID player) {
        return dirtyPlayers.contains(player);
    }
}
