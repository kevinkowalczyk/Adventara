package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.PlayerAchievementStatistics.PLAYER_ACHIEVEMENT_STATISTICS;
import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.PlayerAchievements.PLAYER_ACHIEVEMENTS;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import java.time.Instant;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class AchievementDaoJooqImpl implements AchievementDao {
    private final DSLContext dslContext;
    private final PlayerRepository playerRepository;

    @Override
    public AchievementSnapshot load(UUID playerId) {
        OptionalLong databasePlayerId = playerRepository.findId(playerId);

        if (databasePlayerId.isEmpty()) {
            return AchievementSnapshot.empty();
        }

        return dslContext.transactionResult(configuration -> {
            DSLContext transaction = DSL.using(configuration);
            long playerRowId = databasePlayerId.getAsLong();
            return new AchievementSnapshot(
                    loadUnlocks(transaction, playerRowId),
                    loadStatistics(transaction, playerRowId));
        });
    }

    @Override
    public void save(UUID playerId, AchievementSnapshot snapshot) {
        if (snapshot.unlocks().isEmpty() && snapshot.statistics().isEmpty()) {
            return;
        }
        long databasePlayerId = playerRepository.getOrCreate(playerId);
        dslContext.transaction(configuration -> {
            DSLContext transaction = DSL.using(configuration);
            saveUnlocks(transaction, databasePlayerId, snapshot.unlocks());
            saveStatistics(transaction, databasePlayerId, snapshot.statistics());
        });
    }

    private static Map<String, Instant> loadUnlocks(
            DSLContext transaction,
            long databasePlayerId
    ) {
        return transaction.select(
                        PLAYER_ACHIEVEMENTS.ACHIEVEMENT_ID, PLAYER_ACHIEVEMENTS.UNLOCKED_AT)
                .from(PLAYER_ACHIEVEMENTS)
                .where(PLAYER_ACHIEVEMENTS.PLAYER_ID.eq(databasePlayerId))
                .fetchMap(record -> record.value1(), record -> Instant.parse(record.value2()));
    }

    private static Map<AchievementStatisticKey, Long> loadStatistics(
            DSLContext transaction,
            long databasePlayerId
    ) {
        return transaction.select(
                        PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE,
                        PLAYER_ACHIEVEMENT_STATISTICS.TARGET,
                        PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS)
                .from(PLAYER_ACHIEVEMENT_STATISTICS)
                .where(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID.eq(databasePlayerId))
                .fetchMap(record -> AchievementStatisticCodec.decode(record.value1(),
                        record.value2()),
                        record -> record.value3());
    }

    private static void saveUnlocks(
            DSLContext transaction,
            long databasePlayerId,
            Map<String, Instant> unlocks
    ) {
        unlocks.forEach((achievementId, unlockedAt) -> transaction.insertInto(PLAYER_ACHIEVEMENTS)
                .set(PLAYER_ACHIEVEMENTS.PLAYER_ID, databasePlayerId)
                .set(PLAYER_ACHIEVEMENTS.ACHIEVEMENT_ID, achievementId)
                .set(PLAYER_ACHIEVEMENTS.UNLOCKED_AT, unlockedAt.toString())
                .onConflictDoNothing()
                .execute());
    }

    private static void saveStatistics(
            DSLContext transaction,
            long databasePlayerId,
            Map<AchievementStatisticKey, Long> statistics
    ) {
        statistics.forEach((statisticKey, progress) ->
                transaction.insertInto(PLAYER_ACHIEVEMENT_STATISTICS)
                        .set(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID, databasePlayerId)
                        .set(PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE,
                                statisticKey.type().name())
                        .set(PLAYER_ACHIEVEMENT_STATISTICS.TARGET,
                                AchievementStatisticCodec.encodeTarget(statisticKey.target()))
                        .set(PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS, progress)
                        .onConflict(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID,
                                PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE,
                                PLAYER_ACHIEVEMENT_STATISTICS.TARGET)
                        .doUpdate()
                        .set(PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS,
                                DSL.greatest(
                                        PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS, DSL.val(progress)))
                        .execute());
    }
}
