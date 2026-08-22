package de.htwsaar.stl.questplugin.skills.domain.model;

public record LevelUpResult(int levelsGained, int newLevel, int currentExperience, int experienceToNextLevel) {

    public static LevelUpResult none(int currentLevel, int currentExperience,  int experienceToNextLevel) {
        return new LevelUpResult(0, currentLevel, currentExperience, experienceToNextLevel);
    }

    public boolean leveledUp() {
        return levelsGained > 0;
    }
}
