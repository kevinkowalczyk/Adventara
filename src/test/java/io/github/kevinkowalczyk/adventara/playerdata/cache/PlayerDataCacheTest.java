package io.github.kevinkowalczyk.adventara.playerdata.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerDataCacheTest {

    private PlayerDataCache cache;

    @BeforeEach
    void setup() {
        cache = new PlayerDataCache();
    }

    @Nested
    class NewCache {

        @Test
        void containsNoDirtyPlayers() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Assert
            assertThat(cache.isDirty(player)).isFalse();
            assertThat(cache.getDirtyVersion(player)).isZero();
            assertThat(cache.getDirtyPlayers()).isEmpty();
        }
    }

    @Nested
    class MarkDirty {

        @Test
        void registersThePlayerAndAssignsAVersion() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            cache.markDirty(player);

            // Assert
            assertThat(cache.isDirty(player)).isTrue();
            assertThat(cache.getDirtyVersion(player)).isPositive();
            assertThat(cache.getDirtyPlayers()).containsExactly(player);
        }

        @Test
        void doesNotReuseVersionAfterRemoval() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.markDirty(player);
            long firstVersion = cache.getDirtyVersion(player);
            cache.remove(player);

            // Act
            cache.markDirty(player);

            // Assert
            assertThat(cache.getDirtyVersion(player)).isGreaterThan(firstVersion);
            assertThat(cache.markClean(player, firstVersion)).isFalse();
            assertThat(cache.isDirty(player)).isTrue();
        }

        @Test
        @Timeout(15)
        void retainsTheLatestVersionWithoutLosingDirtyStateUnderConcurrency() throws Exception {
            // Arrange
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
                // Act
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

            // Assert
            assertThat(cache.isDirty(player)).isTrue();
            assertThat(cache.getDirtyVersion(player)).isEqualTo(updateCount);
        }
    }

    @Nested
    class MarkClean {

        @Test
        void removesAnUnchangedDirtyVersion() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.markDirty(player);
            long savedVersion = cache.getDirtyVersion(player);

            // Act
            boolean cleaned = cache.markClean(player, savedVersion);

            // Assert
            assertThat(cleaned).isTrue();
            assertThat(cache.isDirty(player)).isFalse();
            assertThat(cache.getDirtyVersion(player)).isZero();
        }

        @Test
        void preservesAChangeNewerThanTheSavedVersion() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.markDirty(player);
            long savedVersion = cache.getDirtyVersion(player);

            cache.markDirty(player);
            long currentVersion = cache.getDirtyVersion(player);

            // Act
            boolean cleaned = cache.markClean(player, savedVersion);

            // Assert
            assertThat(cleaned).isFalse();
            assertThat(cache.isDirty(player)).isTrue();
            assertThat(cache.getDirtyVersion(player)).isEqualTo(currentVersion);
        }
    }

    @Nested
    class RemoveAndClear {

        @Test
        void onlyAffectTheSelectedScope() {
            // Arrange
            UUID firstPlayer = UUID.randomUUID();
            UUID secondPlayer = UUID.randomUUID();
            cache.markDirty(firstPlayer);
            cache.markDirty(secondPlayer);

            // Act
            cache.remove(firstPlayer);

            // Assert
            assertThat(cache.getDirtyPlayers()).containsExactly(secondPlayer);

            // Act
            cache.clear();

            // Assert
            assertThat(cache.getDirtyPlayers()).isEmpty();
        }
    }

    @Nested
    class GetDirtyPlayers {

        @Test
        void returnsADetachedUnmodifiableSnapshot() {
            // Arrange
            UUID firstPlayer = UUID.randomUUID();
            UUID secondPlayer = UUID.randomUUID();
            cache.markDirty(firstPlayer);
            Set<UUID> snapshot = cache.getDirtyPlayers();

            // Act
            cache.markDirty(secondPlayer);

            // Assert
            assertThat(snapshot).containsExactly(firstPlayer);
            assertThatThrownBy(() -> snapshot.add(secondPlayer))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
