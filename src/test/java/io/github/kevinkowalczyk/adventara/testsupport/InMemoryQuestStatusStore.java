package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Map-backed status store for application tests that do not need the player-data cache. */
public final class InMemoryQuestStatusStore implements QuestStatusStore {

    private final Map<UUID, Map<QuestId, QuestStatus>> statuses = new HashMap<>();

    @Override
    public Optional<QuestStatus> get(UUID player, QuestId questId) {
        return Optional.ofNullable(statuses.getOrDefault(player, Map.of()).get(questId));
    }

    @Override
    public PlayerQuestStatuses getAll(UUID player) {
        return new PlayerQuestStatuses(player, statuses.getOrDefault(player, Map.of()));
    }

    @Override
    public void put(UUID player, QuestId questId, QuestStatus status) {
        statuses.computeIfAbsent(player, ignored -> new HashMap<>()).put(questId, status);
    }
}
