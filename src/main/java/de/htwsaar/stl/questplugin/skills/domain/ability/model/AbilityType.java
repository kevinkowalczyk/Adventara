package de.htwsaar.stl.questplugin.skills.domain.ability.model;

import lombok.Getter;

@Getter
public enum AbilityType {
    DOUBLE_DROP_CHANCE(AbilityValueFormat.CHANCE_PERCENT),
    XP_MULTIPLIER(AbilityValueFormat.MULTIPLIER),
    MAX_HEALTH(AbilityValueFormat.MULTIPLIER),
    ATTACK_DAMAGE(AbilityValueFormat.MULTIPLIER),
    TREE_FELLER(AbilityValueFormat.DURATION_SECONDS),
    AUTO_PLANT_SAPLING(AbilityValueFormat.CHANCE_PERCENT),
    CRITICAL_DAMAGE(AbilityValueFormat.MULTIPLIER),
    CRITICAL_CHANCE(AbilityValueFormat.CHANCE_PERCENT),
    LIFE_STEAL(AbilityValueFormat.CHANCE_PERCENT),
    SUPER_BREAKER(AbilityValueFormat.DURATION_SECONDS);

    private final AbilityValueFormat valueFormat;

    AbilityType(AbilityValueFormat valueFormat) {
        this.valueFormat = valueFormat;
    }
}