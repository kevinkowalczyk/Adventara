package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.testsupport.ConcurrentDatabaseIntegrationTestConfig;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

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

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = ConcurrentDatabaseIntegrationTestConfig.class)
class PlayerRepositoryTest extends DatabaseIntegrationTest {

    @Autowired
    private PlayerRepository playerRepository;

    @Test
    void findId_ShouldReturnEmptyForUnknownPlayer() {
        assertThat(playerRepository.findId(UUID.randomUUID()))
                .isEqualTo(OptionalLong.empty());
    }

    @Test
    void getOrCreate_ShouldCreateStableIdForUuid() {
        UUID player = UUID.randomUUID();

        long firstId = playerRepository.getOrCreate(player);
        long secondId = playerRepository.getOrCreate(player);

        assertThat(secondId).isEqualTo(firstId);
        assertThat(playerRepository.findId(player)).hasValue(firstId);
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(1);
    }

    @Test
    void getOrCreate_ShouldAssignDifferentIdsToDifferentPlayers() {
        long firstId = playerRepository.getOrCreate(UUID.randomUUID());
        long secondId = playerRepository.getOrCreate(UUID.randomUUID());

        assertThat(secondId).isNotEqualTo(firstId);
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(2);
    }

    @Test
    @Timeout(15)
    void concurrentGetOrCreate_ShouldCreateExactlyOnePlayerRow() throws Exception {
        UUID player = UUID.randomUUID();
        int workerCount = 8;
        CountDownLatch workersReady = new CountDownLatch(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Long>> calls = IntStream.range(0, 100)
                .mapToObj(ignored -> (Callable<Long>) () -> {
                    workersReady.countDown();
                    start.await();
                    return playerRepository.getOrCreate(player);
                })
                .toList();

        ExecutorService executor = Executors.newFixedThreadPool(workerCount);
        try {
            List<Future<Long>> futures = new ArrayList<>();
            calls.forEach(call -> futures.add(executor.submit(call)));

            assertThat(workersReady.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Long> results = new ArrayList<>();
            for (Future<Long> future : futures) {
                results.add(future.get(5, TimeUnit.SECONDS));
            }

            assertThat(results).containsOnly(results.getFirst());
        } finally {
            executor.shutdownNow();
            assertThat(executor.awaitTermination(5, TimeUnit.SECONDS)).isTrue();
        }

        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(1);
    }
}
