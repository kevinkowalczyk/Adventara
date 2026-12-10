package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gameplay status store plus the bulk operations used by load, save and unload. */
@Component
@RequiredArgsConstructor
public final class QuestStatusCache implements QuestStatusStore {

    private final Map<UUID, Map<QuestId, QuestStatus>> questStatusCache = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public void put(final UUID player, final QuestId questName, final QuestStatus questStatus) {
        questStatusCache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(questName, questStatus);


        playerDataCache.markDirty(player);
    }

    public void putAll(PlayerQuestStatuses snapshot) {
        questStatusCache.put(snapshot.player(), new ConcurrentHashMap<>(snapshot.statuses()));
    }

    @Override
    public Optional<QuestStatus> get(UUID player, QuestId questName) {
        Map<QuestId, QuestStatus> statuses = questStatusCache.get(player);

        if (statuses == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(statuses.get(questName));
    }

    @Override
    public PlayerQuestStatuses getAll(UUID player) {
        return snapshotOf(player, questStatusCache.get(player));
    }

    public PlayerQuestStatuses remove(UUID player) {
        return snapshotOf(player, questStatusCache.remove(player));
    }

    public List<PlayerQuestStatuses> getAllCached() {
        return List.copyOf(questStatusCache.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    private static PlayerQuestStatuses snapshotOf(UUID player, Map<QuestId, QuestStatus> statuses) {
        return statuses == null
                ? PlayerQuestStatuses.empty(player)
                : new PlayerQuestStatuses(player, statuses);
    }

    public void empty() {
        questStatusCache.clear();
    }
}
