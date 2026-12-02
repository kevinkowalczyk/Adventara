package io.github.kevinkowalczyk.adventara.achievement.application.port.inbound;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import java.util.UUID;

/** Builds the player-facing achievement overview for menus. */
public interface AchievementOverviewQuery {
    /**
     * Builds a consistent display snapshot without database access or unlock side effects.
     *
     * @param playerId owner of the snapshot
     * @return current definitions and progress, or a loading/failed snapshot before reconciliation
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    AchievementOverview overview(UUID playerId);
}
