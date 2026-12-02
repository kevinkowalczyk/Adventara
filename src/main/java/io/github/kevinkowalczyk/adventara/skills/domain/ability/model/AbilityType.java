package io.github.kevinkowalczyk.adventara.skills.domain.ability.model;

import lombok.Getter;

@Getter
public enum AbilityType {
    DOUBLE_DROP_CHANCE(AbilityValueFormat.CHANCE_PERCENT, AbilityValueDirection.HIGHER_IS_BETTER),
    XP_MULTIPLIER(AbilityValueFormat.MULTIPLIER, AbilityValueDirection.HIGHER_IS_BETTER),
    MAX_HEALTH(AbilityValueFormat.MULTIPLIER, AbilityValueDirection.HIGHER_IS_BETTER),
    ATTACK_DAMAGE(AbilityValueFormat.MULTIPLIER, AbilityValueDirection.HIGHER_IS_BETTER),
    TREE_FELLER(AbilityValueFormat.DURATION_SECONDS, AbilityValueDirection.LOWER_IS_BETTER),
    AUTO_PLANT_SAPLING(AbilityValueFormat.CHANCE_PERCENT, AbilityValueDirection.HIGHER_IS_BETTER),
    SUPER_BREAKER(AbilityValueFormat.DURATION_SECONDS, AbilityValueDirection.LOWER_IS_BETTER),
    CRITICAL_DAMAGE(AbilityValueFormat.MULTIPLIER, AbilityValueDirection.HIGHER_IS_BETTER),
    LIFE_STEAL(AbilityValueFormat.CHANCE_PERCENT, AbilityValueDirection.HIGHER_IS_BETTER),
    CRITICAL_CHANCE(AbilityValueFormat.CHANCE_PERCENT, AbilityValueDirection.HIGHER_IS_BETTER);

    private final AbilityValueFormat valueFormat;
    private final AbilityValueDirection direction;

    AbilityType(AbilityValueFormat valueFormat, AbilityValueDirection direction) {
        this.valueFormat = valueFormat;
        this.direction = direction;
    }
}