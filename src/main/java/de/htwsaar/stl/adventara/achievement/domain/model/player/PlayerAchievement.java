package de.htwsaar.stl.adventara.achievement.domain.model.player;

import java.time.Instant;
import java.util.UUID;
import lombok.Value;

/** Once unlocked, identity and UTC timestamp remain stable. */
@Value
public class PlayerAchievement {
    UUID player;
    String achievementId;
    Instant unlockedAt;
}
