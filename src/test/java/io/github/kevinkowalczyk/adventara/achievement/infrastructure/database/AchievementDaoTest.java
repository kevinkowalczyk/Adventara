package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class AchievementDaoTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final AchievementDao dao = new TestDaos(database).achievements;

    private final UUID player = UUID.randomUUID();
    private final Instant unlockedAt = Instant.parse("2026-10-05T12:00:00Z");
    private final AchievementStatisticKey oakLogBroken = new AchievementStatisticKey(
            ActionStatisticType.BLOCK_BROKEN,
            new AchievementTarget.Block(BlockKey.minecraft("oak_log")));

    @Nested
    class Save {

        @Test
        void keepsTheFirstUnlockTimeAndSharesCountersAcrossThresholds() {
            // Arrange
            dao.save(player, new AchievementSnapshot(
                    Map.of("historical_removed_id", unlockedAt), Map.of(oakLogBroken, 3L)));

            // Act
            dao.save(player, new AchievementSnapshot(
                    Map.of("historical_removed_id", unlockedAt.plusSeconds(60)), Map.of(oakLogBroken, 7L)));

            // Assert
            assertThat(dao.load(player).unlocks()).containsEntry("historical_removed_id", unlockedAt).hasSize(1);
            assertThat(dao.load(player).statistics()).containsEntry(oakLogBroken, 7L).hasSize(1);
        }

        @Test
        void persistsUnlocksAndStatisticsIndependentlyWithoutCreatingEmptyPlayers() {
            // Arrange
            UUID emptyPlayer = UUID.randomUUID();
            UUID unlockedPlayer = UUID.randomUUID();
            UUID progressingPlayer = UUID.randomUUID();
            var unlocksOnly = new AchievementSnapshot(Map.of("first", unlockedAt), Map.of());
            var statisticsOnly = new AchievementSnapshot(Map.of(), Map.of(oakLogBroken, 3L));

            // Act
            dao.save(emptyPlayer, AchievementSnapshot.empty());
            dao.save(unlockedPlayer, unlocksOnly);
            dao.save(progressingPlayer, statisticsOnly);

            // Assert
            assertThat(dao.load(unlockedPlayer)).isEqualTo(unlocksOnly);
            assertThat(dao.load(progressingPlayer)).isEqualTo(statisticsOnly);
            assertThat(database.count("players")).isEqualTo(2);
            assertThat(dao.load(emptyPlayer)).isEqualTo(AchievementSnapshot.empty());
        }
    }

    @Nested
    class Load {

        @Test
        void returnsAnEmptySnapshotForANewPlayer() {
            // Act
            AchievementSnapshot snapshot = dao.load(UUID.randomUUID());

            // Assert
            assertThat(snapshot).isEqualTo(AchievementSnapshot.empty());
        }
    }
}
