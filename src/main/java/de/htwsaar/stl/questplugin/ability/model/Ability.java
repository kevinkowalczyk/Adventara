package de.htwsaar.stl.questplugin.ability.model;

import lombok.Getter;

@Getter
public class Ability {

//    private static final int EXPERIENCE_POINTS_FOR_LEVEL_UP = 100;

    private int abilityLevel;
    private int currentExperience;
    private final AbilityType abilityType; // welche Fähigkeit zB. WOODCUTTING

    public Ability(AbilityType abilityType) {
        this.abilityType = abilityType;
        this.abilityLevel = 1;
        this.currentExperience = 0;
    }

    public Ability(int abilityLevel, int currentExperience, AbilityType abilityType) {
        this.abilityLevel = abilityLevel;
        this.currentExperience = currentExperience;
        this.abilityType = abilityType;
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

    //prüft ob ein oder mehrere Levelaufstiege möglich sind und erhöht die levels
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