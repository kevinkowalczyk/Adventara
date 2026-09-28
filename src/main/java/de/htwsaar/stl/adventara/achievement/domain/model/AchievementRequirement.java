package de.htwsaar.stl.adventara.achievement.domain.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AchievementRequirement {

    private AchievementRequirementType type;
    private int amount;
}
