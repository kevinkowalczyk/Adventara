package de.htwsaar.stl.questplugin.skills.registry;

import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityRegistry;
import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class AbilityRegistryTest {

    private AbilityRegistry registry;

    @BeforeEach
    void setUp() {
        AbilityDefinition doubleDrop = new AbilityDefinition(
                SkillType.MINING,
                AbilityType.DOUBLE_DROP_CHANCE,
                new TreeMap<>(Map.of(
                        1, new AbilityValue(0.0),
                        10, new AbilityValue(0.15),
                        25, new AbilityValue(0.30)
                ))
        );

        AbilityDefinition xpMultiplier = new AbilityDefinition(
                SkillType.MINING,
                AbilityType.XP_MULTIPLIER,
                new TreeMap<>(Map.of(
                        1, new AbilityValue(1.0),
                        5, new AbilityValue(1.1)
                ))
        );

        registry = new AbilityRegistry(
                List.of(doubleDrop, xpMultiplier)
        );
    }

    @Test
    void abilityTypesFor_ShouldReturnAbilitiesForSkill() {
        Set<AbilityType> result =
                registry.abilityTypesFor(SkillType.MINING);

        assertThat(result)
                .containsExactlyInAnyOrder(
                        AbilityType.DOUBLE_DROP_CHANCE,
                        AbilityType.XP_MULTIPLIER
                );
    }

    @Test
    void abilityTypesFor_ShouldReturnEmptySet_WhenSkillDoesNotExist() {
        Set<AbilityType> result =
                registry.abilityTypesFor(SkillType.COMBAT);

        assertThat(result).isEmpty();
    }

    @Test
    void highestApplicableAbility_ShouldReturnExactLevel() {
        Optional<AbilityValue> result =
                registry.highestApplicableAbility(
                        SkillType.MINING,
                        AbilityType.DOUBLE_DROP_CHANCE,
                        10
                );

        assertThat(result)
                .isPresent()
                .get()
                .extracting(AbilityValue::value)
                .isEqualTo(0.15);
    }

    @Test
    void highestApplicableAbility_ShouldReturnPreviousLevel_WhenNoExactLevelExists() {
        Optional<AbilityValue> result =
                registry.highestApplicableAbility(
                        SkillType.MINING,
                        AbilityType.DOUBLE_DROP_CHANCE,
                        20
                );

        assertThat(result)
                .isPresent()
                .get()
                .extracting(AbilityValue::value)
                .isEqualTo(0.15);
    }

    @Test
    void highestApplicableAbility_ShouldReturnEmpty_WhenPlayerLevelIsBelowFirstLevel() {
        Optional<AbilityValue> result =
                registry.highestApplicableAbility(
                        SkillType.MINING,
                        AbilityType.DOUBLE_DROP_CHANCE,
                        0
                );

        assertThat(result).isEmpty();
    }

    @Test
    void highestApplicableAbility_ShouldReturnEmpty_WhenAbilityDoesNotExist() {
        Optional<AbilityValue> result =
                registry.highestApplicableAbility(
                        SkillType.MINING,
                        AbilityType.TREE_FELLER,
                        10
                );

        assertThat(result).isEmpty();
    }
}