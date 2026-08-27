package de.htwsaar.stl.questplugin.achievement.model;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
//ein bestimmter Spieler hat ein bestimmtes Achievement
// zu einem bestimmten Zeitpunkt freigeschaltet
public class PlayerAchievement {

    private final UUID player;
    private final AchievementType achievementType;
    private final LocalDateTime unlockedAt;

}
