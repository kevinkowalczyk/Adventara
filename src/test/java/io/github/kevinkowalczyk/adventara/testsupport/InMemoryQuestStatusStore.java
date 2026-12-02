package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.application.port.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Map-backed status store for application tests that do not need the player-data cache. */
public final class InMemoryQuestStatusStore implements QuestStatusStore {

    private final Map<UUID, Map<String, QuestStatus>> statuses = new HashMap<>();

    @Override
    public Optional<QuestStatus> get(UUID player, String questKey) {
        return Optional.ofNullable(statuses.getOrDefault(player, Map.of()).get(questKey));
    }

    @Override
    public Map<String, QuestStatus> getAll(UUID player) {
        return Map.copyOf(statuses.getOrDefault(player, Map.of()));
    }

    @Override
    public void put(UUID player, String questKey, QuestStatus status) {
        statuses.computeIfAbsent(player, ignored -> new HashMap<>()).put(questKey, status);
    }
}
