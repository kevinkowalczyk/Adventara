package de.htwsaar.stl.adventara.achievement.domain.model.player;

import java.time.Instant;
import java.util.UUID;

/**
 * Once unlocked, identity and UTC timestamp remain stable.
 */
public record PlayerAchievement(
        UUID player,
        String achievementId,
        Instant unlockedAt
) {}
