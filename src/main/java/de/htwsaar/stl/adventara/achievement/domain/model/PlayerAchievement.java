package de.htwsaar.stl.adventara.achievement.domain.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
//ein bestimmter Spieler hat ein bestimmtes Achievement
// zu einem bestimmten Zeitpunkt freigeschaltet
public class PlayerAchievement {

    private final UUID player;
    private final AchievementType achievementType;
    private final LocalDateTime unlockedAt;

}
