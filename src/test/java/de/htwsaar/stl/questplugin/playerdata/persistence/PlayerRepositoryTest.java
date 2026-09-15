package de.htwsaar.stl.questplugin.playerdata.persistence;

import de.htwsaar.stl.questplugin.TestConfig;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TestConfig.class)
class PlayerRepositoryTest {

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private DSLContext dsl;

    @BeforeEach
    void setup() {
        dsl.execute("DELETE FROM players");
    }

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
    void concurrentGetOrCreate_ShouldCreateExactlyOnePlayerRow() throws Exception {
        UUID player = UUID.randomUUID();
        List<Callable<Long>> calls = IntStream.range(0, 100)
                .mapToObj(ignored -> (Callable<Long>) () -> playerRepository.getOrCreate(player))
                .toList();

        ExecutorService executor = Executors.newFixedThreadPool(8);
        List<Future<Long>> results;
        try {
            results = executor.invokeAll(calls);
        } finally {
            executor.shutdownNow();
        }

        assertThat(results)
                .extracting(future -> future.get())
                .containsOnly(results.getFirst().get());
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(1);
    }
}
