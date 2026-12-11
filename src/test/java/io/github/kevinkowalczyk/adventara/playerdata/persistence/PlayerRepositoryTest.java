package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.io.TempDir;

class PlayerRepositoryTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final PlayerRepository playerRepository = new PlayerRepositoryJooqImpl(database.dsl());

    @Nested
    class FindId {

        @Test
        void isEmptyForAnUnknownPlayer() {
            // Act
            OptionalLong id = playerRepository.findId(UUID.randomUUID());

            // Assert
            assertThat(id).isEqualTo(OptionalLong.empty());
        }
    }

    @Nested
    class GetOrCreate {

        @Test
        void keepsTheSameIdForTheSameUuid() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            long firstId = playerRepository.getOrCreate(player);
            long secondId = playerRepository.getOrCreate(player);

            // Assert
            assertThat(secondId).isEqualTo(firstId);
            assertThat(playerRepository.findId(player)).hasValue(firstId);
            assertThat(database.count("players")).isEqualTo(1);
        }

        @Test
        void assignsDifferentIdsToDifferentPlayers() {
            // Act
            long firstId = playerRepository.getOrCreate(UUID.randomUUID());
            long secondId = playerRepository.getOrCreate(UUID.randomUUID());

            // Assert
            assertThat(secondId).isNotEqualTo(firstId);
            assertThat(database.count("players")).isEqualTo(2);
        }
    }

    /** Needs several real connections at once, so it runs on a pooled database file. */
    @Nested
    class ConcurrentGetOrCreate {

        private static final int WORKERS = 8;

        @TempDir
        Path directory;

        private TestDatabase pooledDatabase;
        private PlayerRepository pooledRepository;
        private ExecutorService executor;

        @BeforeEach
        void openPooledDatabase() {
            pooledDatabase = TestDatabase.pooledFile(directory);
            pooledRepository = new PlayerRepositoryJooqImpl(pooledDatabase.dsl());
            executor = Executors.newFixedThreadPool(WORKERS);
        }

        @AfterEach
        void closePooledDatabase() throws InterruptedException {
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
            pooledDatabase.close();
        }

        @Test
        @Timeout(15)
        void createsExactlyOnePlayerRow() throws Exception {
            // Arrange
            UUID player = UUID.randomUUID();
            CountDownLatch workersReady = new CountDownLatch(WORKERS);
            CountDownLatch start = new CountDownLatch(1);
            List<Callable<Long>> calls = IntStream.range(0, 100)
                    .mapToObj(ignored -> (Callable<Long>) () -> {
                        workersReady.countDown();
                        start.await();
                        return pooledRepository.getOrCreate(player);
                    })
                    .toList();
            List<Future<Long>> futures = new ArrayList<>();
            calls.forEach(call -> futures.add(executor.submit(call)));
            assertThat(workersReady.await(5, TimeUnit.SECONDS)).isTrue();

            // Act
            start.countDown();
            List<Long> results = new ArrayList<>();
            for (Future<Long> future : futures) {
                results.add(future.get(5, TimeUnit.SECONDS));
            }

            // Assert
            assertThat(results).containsOnly(results.getFirst());
            assertThat(pooledDatabase.count("players")).isEqualTo(1);
        }
    }
}
