package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Runs the real stores against SQLite through the production {@link DatabaseWorker} thread. The other player-data
 * tests use an inline worker, so they cannot show that loads, saves and unloads also work when the database work
 * really happens on another thread and callers wait for it.
 */
class PlayerDataRealWorkerIntegrationTest {

    private static final long WAIT_SECONDS = 10;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DatabaseWorker worker = new DatabaseWorker();
    private final PlayerDataPersistenceFixture fixture =
            PlayerDataPersistenceFixture.builder(database).worker(worker).build();

    private final PlayerDataPersistenceService persistence = fixture.persistence;
    private final PlayerLoadCoordinator playerLoads = fixture.coordinator;
    private final PlayerDataCache playerDataCache = fixture.playerData;
    private final SkillCache skillCache = fixture.skillCache;
    private final SkillsDao skillsDao = fixture.daos.skills;

    @AfterEach
    void stopWorker() {
        worker.close();
    }

    @Nested
    class Worker {

        @Test
        void runsWorkOnItsOwnThread() {
            // Act
            String workerThread = worker.call(() -> Thread.currentThread().getName());

            // Assert
            // An inline worker would run on the test thread instead.
            assertThat(workerThread).isEqualTo("Adventara-Database");
            assertThat(workerThread).isNotEqualTo(Thread.currentThread().getName());
        }
    }

    @Nested
    class LoadSaveAndUnload {

        @Test
        @Timeout(30)
        void persistsAChangeThroughTheWorkerThread() throws Exception {
            // Arrange
            UUID player = UUID.randomUUID();
            skillsDao.saveSkills(player, List.of(new SkillSnapshot(2, 10, SkillType.MINING)));
            boolean loaded = PlayerLogins.joinAndLoad(playerLoads, persistence, player)
                    .get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertThat(loaded).isTrue();
            assertThat(skillCache.getSkill(player, SkillType.MINING))
                    .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                            .isEqualTo(new SkillSnapshot(2, 10, SkillType.MINING)));
            skillCache.saveSkill(player, new Skill(3, 50, SkillType.MINING));

            // Act
            persistence.saveAndRemove(player).get(WAIT_SECONDS, TimeUnit.SECONDS);

            // Assert
            assertThat(skillsDao.getSkill(player, SkillType.MINING))
                    .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                            .isEqualTo(new SkillSnapshot(3, 50, SkillType.MINING)));
            assertThat(skillCache.getSkill(player, SkillType.MINING)).as("unloaded after the save").isEmpty();
            assertThat(playerDataCache.isDirty(player)).isFalse();
        }

        @Test
        @Timeout(60)
        void handlesManyPlayersAtOnce() throws Exception {
            // Arrange
            List<UUID> players = IntStream.range(0, 24).mapToObj(ignored -> UUID.randomUUID()).toList();
            ExecutorService connections = Executors.newFixedThreadPool(8);

            // Act
            try {
                List<CompletableFuture<Void>> sessions = IntStream.range(0, players.size())
                        .mapToObj(index -> CompletableFuture.runAsync(
                                () -> playOneSession(players.get(index), index + 1), connections))
                        .toList();
                CompletableFuture.allOf(sessions.toArray(CompletableFuture[]::new))
                        .get(WAIT_SECONDS * 3, TimeUnit.SECONDS);
            } finally {
                connections.shutdownNow();
            }

            // Assert
            for (int index = 0; index < players.size(); index++) {
                UUID player = players.get(index);
                int level = index + 1;
                assertThat(skillsDao.getSkill(player, SkillType.COMBAT))
                        .as("saved skill of player %d", index)
                        .hasValueSatisfying(skill -> assertThat(skill.snapshot())
                                .isEqualTo(new SkillSnapshot(level, level * 10, SkillType.COMBAT)));
                assertThat(skillCache.getSkill(player, SkillType.COMBAT)).isEmpty();
                assertThat(playerDataCache.isDirty(player)).isFalse();
            }
        }
    }

    /** One connection: load, change something, leave; waits like the server threads do. */
    private void playOneSession(UUID player, int level) {
        try {
            boolean loaded = PlayerLogins.joinAndLoad(playerLoads, persistence, player)
                    .get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertThat(loaded).isTrue();
            skillCache.saveSkill(player, new Skill(level, level * 10, SkillType.COMBAT));
            persistence.saveAndRemove(player).get(WAIT_SECONDS, TimeUnit.SECONDS);
        } catch (Exception failure) {
            throw new IllegalStateException("session of " + player + " failed", failure);
        }
    }
}
