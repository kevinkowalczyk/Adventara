package de.htwsaar.stl.questplugin.achievement.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AchievementDefinition {

    private final AchievementType achievementType;
    private final String title;
    private final String description;
    private final AchievementRank rank;
    private final AchievementRequirement requirement;

}
