package de.htwsaar.stl.questplugin.achievement.model;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class AchievementConfig {

    private Map<AchievementType, Achievement> achievements;

}
