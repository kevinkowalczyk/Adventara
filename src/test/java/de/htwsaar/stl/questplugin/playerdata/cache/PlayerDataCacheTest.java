package de.htwsaar.stl.questplugin.playerdata.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerDataCacheTest {

    private PlayerDataCache cache;

    @BeforeEach
    void setup() {
        cache = new PlayerDataCacheImpl();
    }

    @Test
    void newCache_ShouldContainNoDirtyPlayers() {
        UUID player = UUID.randomUUID();

        assertThat(cache.isDirty(player)).isFalse();
        assertThat(cache.getDirtyVersion(player)).isZero();
        assertThat(cache.getDirtyPlayers()).isEmpty();
    }

    @Test
    void markDirty_ShouldRegisterPlayerAndAssignVersion() {
        UUID player = UUID.randomUUID();

        cache.markDirty(player);

        assertThat(cache.isDirty(player)).isTrue();
        assertThat(cache.getDirtyVersion(player)).isPositive();
        assertThat(cache.getDirtyPlayers()).containsExactly(player);
    }

    @Test
    void markClean_ShouldRemoveUnchangedDirtyVersion() {
        UUID player = UUID.randomUUID();
        cache.markDirty(player);
        long savedVersion = cache.getDirtyVersion(player);

        boolean cleaned = cache.markClean(player, savedVersion);

        assertThat(cleaned).isTrue();
        assertThat(cache.isDirty(player)).isFalse();
        assertThat(cache.getDirtyVersion(player)).isZero();
    }

    @Test
    void markClean_ShouldPreserveChangeNewerThanSavedVersion() {
        UUID player = UUID.randomUUID();
        cache.markDirty(player);
        long savedVersion = cache.getDirtyVersion(player);

        cache.markDirty(player);
        long currentVersion = cache.getDirtyVersion(player);

        assertThat(cache.markClean(player, savedVersion)).isFalse();
        assertThat(cache.isDirty(player)).isTrue();
        assertThat(cache.getDirtyVersion(player)).isEqualTo(currentVersion);
    }

    @Test
    void newDirtyPeriod_ShouldNotReuseVersionAfterRemoval() {
        UUID player = UUID.randomUUID();
        cache.markDirty(player);
        long firstVersion = cache.getDirtyVersion(player);
        cache.remove(player);

        cache.markDirty(player);

        assertThat(cache.getDirtyVersion(player)).isGreaterThan(firstVersion);
        assertThat(cache.markClean(player, firstVersion)).isFalse();
        assertThat(cache.isDirty(player)).isTrue();
    }

    @Test
    void removeAndClear_ShouldOnlyAffectSelectedScope() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        cache.markDirty(firstPlayer);
        cache.markDirty(secondPlayer);

        cache.remove(firstPlayer);

        assertThat(cache.getDirtyPlayers()).containsExactly(secondPlayer);

        cache.clear();

        assertThat(cache.getDirtyPlayers()).isEmpty();
    }

    @Test
    void getDirtyPlayers_ShouldReturnDetachedUnmodifiableSnapshot() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        cache.markDirty(firstPlayer);
        Set<UUID> snapshot = cache.getDirtyPlayers();

        cache.markDirty(secondPlayer);

        assertThat(snapshot).containsExactly(firstPlayer);
        assertThatThrownBy(() -> snapshot.add(secondPlayer))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @RepeatedTest(10)
    void concurrentMarkDirty_ShouldRetainLatestVersionWithoutLosingDirtyState() throws Exception {
        UUID player = UUID.randomUUID();
        int updateCount = 1_000;
        List<Callable<Void>> updates = IntStream.range(0, updateCount)
                .mapToObj(ignored -> (Callable<Void>) () -> {
                    cache.markDirty(player);
                    return null;
                })
                .toList();

        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<Void>> results = executor.invokeAll(updates);
            for (Future<Void> result : results) {
                result.get();
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(cache.isDirty(player)).isTrue();
        assertThat(cache.getDirtyVersion(player)).isEqualTo(updateCount);
    }
}
