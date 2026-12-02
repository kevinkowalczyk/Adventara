package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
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
        PlayerDataCache playerDataCache = new PlayerDataCacheImpl();
        cache = new QuestProgressCacheImpl(playerDataCache);
    }

    @Test
    void put_ShouldInsertPlayerIntoCache() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = new QuestProgress(Map.of(), Map.of());

        cache.put(player, "TestQuest", progress);

        assertThat(cache.get(player, "TestQuest"))
                .contains(progress);
    }

    @Test
    void putAll_ShouldInsertAllQuestProgress() {
        UUID player = UUID.randomUUID();

        QuestProgress progress1 = new QuestProgress(Map.of(), Map.of());
        QuestProgress progress2 = new QuestProgress(Map.of(), Map.of());

        Map<String, QuestProgress> progress = Map.of(
                "Quest-1", progress1,
                "Quest-2", progress2
        );

        cache.putAll(player, progress);

        assertThat(cache.getAll(player))
                .containsExactlyInAnyOrderEntriesOf(progress);
    }

    @Test
    void get_ShouldReturnEmpty_WhenQuestDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(cache.get(player, "UnknownQuest"))
                .isEmpty();
    }

    @Test
    void getAll_ShouldReturnEmptyMap_WhenPlayerDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(cache.getAll(player))
                .isEmpty();
    }

    @Test
    void remove_ShouldRemovePlayerFromCache() {
        UUID player = UUID.randomUUID();

        cache.put(player, "TestQuest", new QuestProgress(Map.of(), Map.of()));

        assertThat(cache.getAll(player))
                .isNotEmpty();

        Map<String, QuestProgress> removed = cache.remove(player);

        assertThat(removed).hasSize(1);
        assertThat(cache.getAll(player))
                .isEmpty();
    }

    @Test
    void getAllCached_ShouldReturnAllCachedPlayers() {
        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        cache.put(player1, "Quest-1", new QuestProgress(Map.of(), Map.of()));
        cache.put(player2, "Quest-2", new QuestProgress(Map.of(), Map.of()));

        assertThat(cache.getAllCached())
                .hasSize(2)
                .containsKeys(player1, player2);
    }

    @Test
    void getAll_ShouldReturnUnmodifiableMap() {
        UUID player = UUID.randomUUID();

        cache.put(player, "TestQuest", new QuestProgress(Map.of(), Map.of()));

        Map<String, QuestProgress> result = cache.getAll(player);

        assertThatThrownBy(() ->
                result.put("AnotherQuest", new QuestProgress(Map.of(), Map.of()))
        ).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void removeProgress_ShouldRememberRemovalForTheNextSaveAndMarkPlayerDirty() {
        PlayerDataCache playerDataCache = new PlayerDataCacheImpl();
        QuestProgressCache dirtyAwareCache = new QuestProgressCacheImpl(playerDataCache);
        UUID player = UUID.randomUUID();
        dirtyAwareCache.putAll(player, Map.of("TestQuest", new QuestProgress(Map.of(), Map.of())));

        dirtyAwareCache.removeProgress(player, "TestQuest");

        assertThat(dirtyAwareCache.get(player, "TestQuest")).isEmpty();
        assertThat(dirtyAwareCache.pendingRemovals(player)).containsExactly("TestQuest");
        assertThat(playerDataCache.getDirtyPlayers()).contains(player);
    }

    @Test
    void clearPendingRemovals_ShouldOnlyForgetRemovalsThatWereSaved() {
        UUID player = UUID.randomUUID();
        cache.removeProgress(player, "Saved");
        cache.removeProgress(player, "RemovedDuringSave");

        cache.clearPendingRemovals(player, Set.of("Saved"));

        assertThat(cache.pendingRemovals(player)).containsExactly("RemovedDuringSave");
    }

    @Test
    void remove_ShouldDropPendingRemovalsWhenThePlayerIsUnloaded() {
        UUID player = UUID.randomUUID();
        cache.removeProgress(player, "TestQuest");

        cache.remove(player);

        assertThat(cache.pendingRemovals(player)).isEmpty();
    }
}
