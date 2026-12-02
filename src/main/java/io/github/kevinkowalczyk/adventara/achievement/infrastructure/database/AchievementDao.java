package io.github.kevinkowalczyk.adventara.achievement.infrastructure.database;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import java.util.UUID;

/** Stores immutable achievement snapshots; callers choose the database execution context. */
public interface AchievementDao {
    /**
     * Reads unlocks and action statistics in one consistent database transaction.
     *
     * @param playerId owner of the persisted values
     * @return immutable snapshot, empty for a player with no stored achievement data
     * @throws IllegalArgumentException if a stored action-counter key cannot be decoded
     * @throws org.jooq.exception.DataAccessException if the database read fails
     */
    AchievementSnapshot load(UUID playerId);

    /**
     * Saves transactionally while preserving original unlock times and monotonic action counters.
     * Historical IDs absent from the current catalogue remain stored.
     *
     * @param playerId owner of the values being saved
     * @param snapshot immutable consistent values captured before database work
     * @throws org.jooq.exception.DataAccessException if the database transaction fails
     */
    void save(UUID playerId, AchievementSnapshot snapshot);
}
