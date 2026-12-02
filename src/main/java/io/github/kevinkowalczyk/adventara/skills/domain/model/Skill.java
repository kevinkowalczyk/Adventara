package io.github.kevinkowalczyk.adventara.skills.domain.model;

import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import lombok.Getter;

@Getter
public class Skill {

    private int abilityLevel;
    private long currentExperience;
    private final SkillType skillType;

    public Skill(SkillType skillType) {
        this.skillType = skillType;
        this.abilityLevel = 1;
        this.currentExperience = 0;
    }

    public Skill(int abilityLevel, long currentExperience, SkillType skillType) {
        this.abilityLevel = abilityLevel;
        this.currentExperience = currentExperience;
        this.skillType = skillType;
    }

    public synchronized LevelUpResult addExperience(long amount, ExperienceCurve curve) {

        if (amount <= 0) {
            return LevelUpResult.none(
                    abilityLevel, currentExperience, curve.xpRequiredForLevel(abilityLevel)
            );
        }

        currentExperience = Math.addExact(currentExperience, amount);
        int levelBefore = abilityLevel;

        while (currentExperience >= curve.xpRequiredForLevel(abilityLevel)) {
            currentExperience -= curve.xpRequiredForLevel(abilityLevel);
            abilityLevel++;
        }

        return new LevelUpResult(
                abilityLevel - levelBefore, abilityLevel, currentExperience, curve.xpRequiredForLevel(abilityLevel)
        );
    }

    public synchronized SkillSnapshot snapshot() {
        return new SkillSnapshot(
                abilityLevel,
                currentExperience,
                skillType
        );
    }

    public synchronized int getAbilityLevel() {
        return abilityLevel;
    }

    public synchronized long getCurrentExperience() {
        return currentExperience;
    }

    public synchronized void setLevel(int level) {
        this.abilityLevel =  level;
    }

    public static Skill createDefault(SkillType type) {
        return new Skill(1, 0, type);
    }
}
