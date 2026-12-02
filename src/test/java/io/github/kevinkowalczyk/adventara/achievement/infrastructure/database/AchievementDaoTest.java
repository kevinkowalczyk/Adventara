package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@org.springframework.test.context.ContextConfiguration(classes = {
        DatabaseIntegrationTestConfig.class,
        AchievementDaoJooqImpl.class})
class AchievementDaoTest extends DatabaseIntegrationTest {
    @Autowired AchievementDao dao;

    @Test
    void save_ShouldKeepFirstUnlockTimeAndShareCountersAcrossThresholds() {
        UUID player = UUID.randomUUID();
        Instant unlockedAt = Instant.parse("2026-10-05T12:00:00Z");
        var key = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("oak_log")));
        dao.save(player, new AchievementSnapshot(Map.of("historical_removed_id", unlockedAt),
                Map.of(key, 3L)));
        dao.save(player, new AchievementSnapshot(Map.of("historical_removed_id",
                unlockedAt.plusSeconds(60)), Map.of(key, 7L)));

        assertThat(dao.load(player).unlocks()).containsEntry("historical_removed_id",
                unlockedAt).hasSize(1);
        assertThat(dao.load(player).statistics()).containsEntry(key, 7L).hasSize(1);
    }

    @Test
    void load_ShouldReturnAnEmptySnapshotForANewPlayer() {
        assertThat(dao.load(UUID.randomUUID())).isEqualTo(AchievementSnapshot.empty());
    }

    @Test
    void save_ShouldPersistUnlocksAndStatisticsIndependentlyWithoutCreatingEmptyPlayers() {
        UUID emptyPlayer = UUID.randomUUID();
        UUID unlockedPlayer = UUID.randomUUID();
        UUID progressingPlayer = UUID.randomUUID();
        Instant unlockedAt = Instant.parse("2026-10-05T12:00:00Z");
        var key = new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Block(BlockKey.minecraft("oak_log")));
        var unlocksOnly = new AchievementSnapshot(Map.of("first", unlockedAt), Map.of());
        var statisticsOnly = new AchievementSnapshot(Map.of(), Map.of(key, 3L));

        dao.save(emptyPlayer, AchievementSnapshot.empty());
        dao.save(unlockedPlayer, unlocksOnly);
        dao.save(progressingPlayer, statisticsOnly);

        assertThat(dao.load(unlockedPlayer)).isEqualTo(unlocksOnly);
        assertThat(dao.load(progressingPlayer)).isEqualTo(statisticsOnly);
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isEqualTo(2);
        assertThat(dao.load(emptyPlayer)).isEqualTo(AchievementSnapshot.empty());
    }
}
