package de.htwsaar.stl.adventara.achievement.domain.model;

import lombok.Value;
import java.time.Instant;
import java.util.UUID;

/** Once unlocked, identity and UTC timestamp remain stable. */
@Value
public class PlayerAchievement {
    UUID player;
    String achievementId;
    Instant unlockedAt;
}
