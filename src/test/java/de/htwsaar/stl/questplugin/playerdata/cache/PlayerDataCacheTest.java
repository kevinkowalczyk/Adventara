package de.htwsaar.stl.questplugin.playerdata.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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

    @Test
    @Timeout(15)
    void concurrentMarkDirty_ShouldRetainLatestVersionWithoutLosingDirtyState() throws Exception {
        UUID player = UUID.randomUUID();
        int updateCount = 1_000;
        int workerCount = 8;
        CountDownLatch workersReady = new CountDownLatch(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Void>> updates = IntStream.range(0, updateCount)
                .mapToObj(ignored -> (Callable<Void>) () -> {
                    workersReady.countDown();
                    start.await();
                    cache.markDirty(player);
                    return null;
                })
                .toList();

        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        try {
            List<Future<Void>> results = new ArrayList<>();
            updates.forEach(update -> results.add(executor.submit(update)));

            assertThat(workersReady.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<Void> result : results) {
                result.get(5, TimeUnit.SECONDS);
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }

        assertThat(cache.isDirty(player)).isTrue();
        assertThat(cache.getDirtyVersion(player)).isEqualTo(updateCount);
    }
}
