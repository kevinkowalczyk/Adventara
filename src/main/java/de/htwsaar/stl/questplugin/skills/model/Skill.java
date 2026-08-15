package de.htwsaar.stl.questplugin.skills.model;

import de.htwsaar.stl.questplugin.skills.model.loader.ExperienceCurve;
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

    public LevelUpResult addExperience(int amount, ExperienceCurve curve) {

        if (amount <= 0) {
            return LevelUpResult.none(
                    abilityLevel, currentExperience, curve.xpRequiredForLevel(abilityLevel)
            );
        }

        currentExperience += amount;
        int levelBefore = abilityLevel;

        while (currentExperience >= curve.xpRequiredForLevel(abilityLevel)) {
            currentExperience -= curve.xpRequiredForLevel(abilityLevel);
            abilityLevel++;
        }

        return new LevelUpResult(
                abilityLevel - levelBefore, abilityLevel, currentExperience, curve.xpRequiredForLevel(abilityLevel)
        );
    }

    public void setLevel(int level) {
        this.abilityLevel =  level;
    }
}