package de.htwsaar.stl.questplugin.skills.model;

import lombok.Getter;

@Getter
public class Skill {

//    private static final int EXPERIENCE_POINTS_FOR_LEVEL_UP = 100;

    private int abilityLevel;
    private int currentExperience;
    private final SkillType skillType;

    public Skill(SkillType skillType) {
        this.skillType = skillType;
        this.abilityLevel = 1;
        this.currentExperience = 0;
    }

    public Skill(int abilityLevel, int currentExperience, SkillType skillType) {
        this.abilityLevel = abilityLevel;
        this.currentExperience = currentExperience;
        this.skillType = skillType;
    }

    public LevelUpResult addExperience(int amount) {

        if (amount <= 0) {
            return LevelUpResult.none(
                    abilityLevel, currentExperience, getExperienceRequiredForNextLevel()
            );
        }

        this.currentExperience += amount;
        int levelBefore = this.abilityLevel;
        checkForLevelUp();
        return new LevelUpResult(
                abilityLevel - levelBefore, abilityLevel, currentExperience, getExperienceRequiredForNextLevel()
        );
    }

    private void checkForLevelUp() {

        while (this.currentExperience >= getExperienceRequiredForNextLevel()) {
            this.currentExperience -= getExperienceRequiredForNextLevel();
            this.abilityLevel++;
        }
    }

    public int getExperienceRequiredForNextLevel() {
        int base = 100;
//        float exponent = 1.05f;
//        return (int) (base * Math.pow(abilityLevel, exponent));
        return base + (50 * abilityLevel);
    }

    public void setLevel(int level) {
        this.abilityLevel =  level;
    }
}