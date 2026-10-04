package de.htwsaar.stl.adventara.achievement.infrastructure.database;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.playerdata.persistence.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import static de.htwsaar.stl.adventara.jooq.generated.tables.PlayerAchievements.PLAYER_ACHIEVEMENTS;
import static de.htwsaar.stl.adventara.jooq.generated.tables.PlayerAchievementStatistics.PLAYER_ACHIEVEMENT_STATISTICS;

@Repository
@RequiredArgsConstructor
public class AchievementDaoJooqImpl implements AchievementDao {
    private final DSLContext dsl;
    private final PlayerRepository players;

    @Override
    public AchievementSnapshot load(UUID player) {
        var playerId = players.findId(player);
        if (playerId.isEmpty()) return AchievementSnapshot.empty();
        return dsl.transactionResult(configuration -> {
            DSLContext transaction = DSL.using(configuration);
            Map<String, Instant> unlocks = transaction.select(PLAYER_ACHIEVEMENTS.ACHIEVEMENT_ID, PLAYER_ACHIEVEMENTS.UNLOCKED_AT)
                    .from(PLAYER_ACHIEVEMENTS).where(PLAYER_ACHIEVEMENTS.PLAYER_ID.eq(playerId.getAsLong()))
                    .fetchMap(record -> record.value1(), record -> Instant.parse(record.value2()));
            Map<AchievementStatisticKey, Long> statistics = transaction.select(
                            PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE, PLAYER_ACHIEVEMENT_STATISTICS.TARGET,
                            PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS)
                    .from(PLAYER_ACHIEVEMENT_STATISTICS)
                    .where(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID.eq(playerId.getAsLong()))
                    .fetchMap(record -> new AchievementStatisticKey(AchievementRequirementType.valueOf(record.value1()),
                            record.value2()), record -> record.value3());
            return new AchievementSnapshot(unlocks, statistics);
        });
    }

    @Override
    public void save(UUID player, AchievementSnapshot snapshot) {
        if (snapshot.unlocks().isEmpty() && snapshot.statistics().isEmpty()) return;
        long playerId = players.getOrCreate(player);
        dsl.transaction(configuration -> {
            DSLContext transaction = DSL.using(configuration);
            snapshot.unlocks().forEach((id, time) -> transaction.insertInto(PLAYER_ACHIEVEMENTS)
                    .set(PLAYER_ACHIEVEMENTS.PLAYER_ID, playerId).set(PLAYER_ACHIEVEMENTS.ACHIEVEMENT_ID, id)
                    .set(PLAYER_ACHIEVEMENTS.UNLOCKED_AT, time.toString()).onConflictDoNothing().execute());
            snapshot.statistics().forEach((key, progress) -> transaction.insertInto(PLAYER_ACHIEVEMENT_STATISTICS)
                    .set(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID, playerId)
                    .set(PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE, key.type().name())
                    .set(PLAYER_ACHIEVEMENT_STATISTICS.TARGET, key.target())
                    .set(PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS, progress)
                    .onConflict(PLAYER_ACHIEVEMENT_STATISTICS.PLAYER_ID,
                            PLAYER_ACHIEVEMENT_STATISTICS.REQUIREMENT_TYPE, PLAYER_ACHIEVEMENT_STATISTICS.TARGET)
                    .doUpdate().set(PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS,
                            DSL.greatest(PLAYER_ACHIEVEMENT_STATISTICS.PROGRESS, DSL.val(progress))).execute());
        });
    }
}
