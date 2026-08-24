package de.htwsaar.stl.questplugin.achievement.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Achievement {

    private String title;
    private String description;
    private AchievementRank rank;
    private AchievementRequirement requirement;

}
