package io.github.kevinkowalczyk.adventara.skills.domain.model;

public record LevelUpResult(int levelsGained, int newLevel, long currentExperience, long experienceToNextLevel) {

    public static LevelUpResult none(int currentLevel, long currentExperience, long experienceToNextLevel) {
        return new LevelUpResult(0, currentLevel, currentExperience, experienceToNextLevel);
    }

    public boolean leveledUp() {
        return levelsGained > 0;
    }
}
