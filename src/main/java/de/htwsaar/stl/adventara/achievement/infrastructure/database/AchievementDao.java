package de.htwsaar.stl.adventara.achievement.infrastructure.database;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementSnapshot;
import java.util.UUID;

public interface AchievementDao {
    AchievementSnapshot load(UUID player);
    void save(UUID player, AchievementSnapshot snapshot);
}
