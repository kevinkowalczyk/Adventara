package de.htwsaar.stl.adventara.achievement.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class AchievementConfig {

    private Map<String, Achievement> achievements;

}