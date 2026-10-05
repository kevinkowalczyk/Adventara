package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public interface AchievementCache {
    /** All mutable state access must remain inside this playerId's coordination boundary. */
    <T> T withPlayer(UUID playerId, Function<AchievementPlayerState, T> action);

    AchievementSnapshot snapshot(UUID playerId);

    void replace(UUID playerId, AchievementSnapshot snapshot);

    void remove(UUID playerId);

    void saveAchievement(PlayerAchievement achievement);

    Optional<PlayerAchievement> getPlayerAchievement(UUID playerId, String achievementId);

    Collection<PlayerAchievement> getAllPlayerAchievements(UUID playerId);

}
