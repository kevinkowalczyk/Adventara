package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestProgressCacheTest {

    private QuestProgressCache cache;

    @BeforeEach
    void setup() {
        PlayerDataCache playerDataCache = new PlayerDataCache();
        cache = new QuestProgressCache(playerDataCache);
    }

    @Test
    void put_ShouldInsertPlayerIntoCache() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = new QuestProgress(Map.of(), Map.of());

        cache.put(player, QuestId.of("TestQuest"), progress);

        assertThat(cache.get(player, QuestId.of("TestQuest")))
                .contains(progress);
    }

    @Test
    void putAll_ShouldInsertAllQuestProgress() {
        UUID player = UUID.randomUUID();

        QuestProgress progress1 = new QuestProgress(Map.of(), Map.of());
        QuestProgress progress2 = new QuestProgress(Map.of(), Map.of());

        Map<QuestId, QuestProgress> progress = Map.of(
                QuestId.of("Quest-1"), progress1,
                QuestId.of("Quest-2"), progress2
        );

        cache.putAll(new PlayerQuestProgress(player, progress));

        assertThat(cache.getAll(player).quests())
                .containsExactlyInAnyOrderEntriesOf(progress);
    }

    @Test
    void get_ShouldReturnEmpty_WhenQuestDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(cache.get(player, QuestId.of("UnknownQuest")))
                .isEmpty();
    }

    @Test
    void getAll_ShouldReturnEmptyMap_WhenPlayerDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(cache.getAll(player).quests())
                .isEmpty();
    }

    @Test
    void remove_ShouldRemovePlayerFromCache() {
        UUID player = UUID.randomUUID();

        cache.put(player, QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()));

        assertThat(cache.getAll(player).quests())
                .isNotEmpty();

        Map<QuestId, QuestProgress> removed = cache.remove(player).quests();

        assertThat(removed).hasSize(1);
        assertThat(cache.getAll(player).quests())
                .isEmpty();
    }

    @Test
    void getAllCached_ShouldReturnAllCachedPlayers() {
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        cache.put(player1, QuestId.of("Quest-1"), new QuestProgress(Map.of(), Map.of()));
        cache.put(player2, QuestId.of("Quest-2"), new QuestProgress(Map.of(), Map.of()));

        assertThat(cache.getAllCached())
                .extracting(PlayerQuestProgress::player)
                .containsExactlyInAnyOrder(player1, player2);
    }

    @Test
    void getAll_ShouldReturnUnmodifiableMap() {
        UUID player = UUID.randomUUID();

        cache.put(player, QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()));

        Map<QuestId, QuestProgress> result = cache.getAll(player).quests();

        assertThatThrownBy(() ->
                result.put(QuestId.of("AnotherQuest"), new QuestProgress(Map.of(), Map.of()))
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void removeProgress_ShouldRememberRemovalForTheNextSaveAndMarkPlayerDirty() {
        PlayerDataCache playerDataCache = new PlayerDataCache();
        QuestProgressCache dirtyAwareCache = new QuestProgressCache(playerDataCache);
        UUID player = UUID.randomUUID();
        dirtyAwareCache.putAll(new PlayerQuestProgress(player, Map.of(QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()))));

        dirtyAwareCache.removeProgress(player, QuestId.of("TestQuest"));

        assertThat(dirtyAwareCache.get(player, QuestId.of("TestQuest"))).isEmpty();
        assertThat(dirtyAwareCache.pendingRemovals(player)).containsExactly(QuestId.of("TestQuest"));
        assertThat(playerDataCache.getDirtyPlayers()).contains(player);
    }

    @Test
    void clearPendingRemovals_ShouldOnlyForgetRemovalsThatWereSaved() {
        UUID player = UUID.randomUUID();
        cache.removeProgress(player, QuestId.of("Saved"));
        cache.removeProgress(player, QuestId.of("RemovedDuringSave"));

        cache.clearPendingRemovals(player, Set.of(QuestId.of("Saved")));

        assertThat(cache.pendingRemovals(player)).containsExactly(QuestId.of("RemovedDuringSave"));
    }

    @Test
    void remove_ShouldDropPendingRemovalsWhenThePlayerIsUnloaded() {
        UUID player = UUID.randomUUID();
        cache.removeProgress(player, QuestId.of("TestQuest"));

        cache.remove(player);

        assertThat(cache.pendingRemovals(player)).isEmpty();
    }
}
