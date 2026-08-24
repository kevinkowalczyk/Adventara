package de.htwsaar.stl.questplugin.achievement.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AchievementRequirement {

    private final AchievementRequirementType type;
    private final int amount;

}
