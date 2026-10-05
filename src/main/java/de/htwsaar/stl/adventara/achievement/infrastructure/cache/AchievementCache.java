package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public interface AchievementCache {
    /** All mutable state access must remain inside this player's coordination boundary. */
    <T> T withPlayer(UUID player, Function<AchievementPlayerState, T> action);
    AchievementSnapshot snapshot(UUID player);
    void replace(UUID player, AchievementSnapshot snapshot);
    void remove(UUID player);
    void saveAchievement(PlayerAchievement achievement);
    Optional<PlayerAchievement> getPlayerAchievement(UUID player, String achievementId);
    Collection<PlayerAchievement> getAllPlayerAchievements(UUID player);
}
