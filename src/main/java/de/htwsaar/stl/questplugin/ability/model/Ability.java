package de.htwsaar.stl.questplugin.ability.model;

import lombok.Getter;

@Getter
public class Ability {

    private static final int EXPERIENCE_POINTS_FOR_LEVEL_UP = 100;

    private int abilityLevel;
    private int currentExperience;
    private final AbilityType abilityType; // welche Fähigkeit zB. WOODCUTTING

    public Ability(AbilityType abilityType) {
        this.abilityType = abilityType;
        this.abilityLevel = 1;
        this.currentExperience = 0;
    }

    public void addExperience(int amount) {

        if(amount <= 0) {
            return;
        }

        this.currentExperience = this.currentExperience + amount;
        checkForLevelUp();
    }

    //prüft ob ein oder mehrere Levelaufstiege möglich sind und erhöht die levels
    private void checkForLevelUp() {

        while(this.currentExperience >= EXPERIENCE_POINTS_FOR_LEVEL_UP) {
            this.currentExperience -= EXPERIENCE_POINTS_FOR_LEVEL_UP;
            this.abilityLevel++;
        }
    }
}
