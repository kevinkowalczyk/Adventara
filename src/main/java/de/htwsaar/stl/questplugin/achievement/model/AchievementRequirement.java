package de.htwsaar.stl.questplugin.achievement.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AchievementRequirement {

    private AchievementRequirementType type;
    private int amount;
}
