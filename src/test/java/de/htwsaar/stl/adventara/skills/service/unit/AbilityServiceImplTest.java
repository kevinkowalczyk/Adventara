package de.htwsaar.stl.adventara.skills.service.unit;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityUpgrade;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityRegistry;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.AbilityServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AbilityServiceImplTest {

    private static final SkillType SKILL_TYPE = SkillType.MINING;
    private AbilityRegistry abilityRegistry;
    private AbilityServiceImpl abilityService;

    @BeforeEach
    void setUp() {
        abilityRegistry = mock(AbilityRegistry.class);
        abilityService = new AbilityServiceImpl(abilityRegistry);
    }

    @Test
    void getUpgrade_ShouldRecognizeHigherMultiplier() {
        // Arrange
        givenAbilityValues(AbilityType.XP_MULTIPLIER, 1.0, 1.5);

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1, 2);

        // Assert
        assertThat(upgrade)
                .as("a larger XP multiplier should count as an upgrade")
                .contains(new AbilityUpgrade(AbilityType.XP_MULTIPLIER,
                        new AbilityValue(1.0), new AbilityValue(1.5)));
    }

    @Test
    void getUpgrade_ShouldRecognizeShorterCooldown() {
        // Arrange
        givenAbilityValues(AbilityType.SUPER_BREAKER, 30.0, 20.0);

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.SUPER_BREAKER, 1, 2);

        // Assert
        assertThat(upgrade)
                .as("a shorter cooldown should count as an upgrade")
                .contains(new AbilityUpgrade(AbilityType.SUPER_BREAKER,
                        new AbilityValue(30.0), new AbilityValue(20.0)));
    }

    @Test
    void getUpgrade_ShouldIgnoreUnchangedValue() {
        // Arrange
        givenAbilityValues(AbilityType.XP_MULTIPLIER, 1.5, 1.5);

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1, 2);

        // Assert
        assertThat(upgrade).as("an unchanged value should not be reported as an upgrade").isEmpty();
    }

    @Test
    void getUpgrade_ShouldIgnoreUnchangedLowerIsBetterValue() {
        // Arrange
        givenAbilityValues(AbilityType.SUPER_BREAKER, 20.0, 20.0);

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.SUPER_BREAKER, 1, 2);

        // Assert
        assertThat(upgrade).as("an unchanged cooldown should not count as an upgrade").isEmpty();
    }

    @Test
    void getUpgrade_ShouldIgnoreMissingPreviousValue() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1))
                .thenReturn(Optional.empty());
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.XP_MULTIPLIER, 2))
                .thenReturn(Optional.of(new AbilityValue(1.5)));

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1, 2);

        // Assert
        assertThat(upgrade).as("an upgrade needs a previous value for comparison").isEmpty();
    }

    @Test
    void getUpgrade_ShouldIgnoreWorseValue() {
        // Arrange
        givenAbilityValues(AbilityType.XP_MULTIPLIER, 1.5, 1.2);

        // Act
        Optional<AbilityUpgrade> upgrade = abilityService.getUpgrade(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1, 2);

        // Assert
        assertThat(upgrade).as("a smaller multiplier should not count as an upgrade").isEmpty();
    }

    @Test
    void rollChance_ShouldRespectZeroAndCertainProbabilities() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 1))
                .thenReturn(Optional.of(new AbilityValue(0.0)));
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 2))
                .thenReturn(Optional.of(new AbilityValue(1.0)));

        // Act
        boolean impossible = abilityService.rollChance(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 1);
        boolean certain = abilityService.rollChance(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 2);

        // Assert
        assertThat(impossible).as("zero probability should never succeed").isFalse();
        assertThat(certain).as("certain probability should always succeed").isTrue();
    }

    @Test
    void rollChance_ShouldFailWhenRandomDrawEqualsProbability() {
        // Arrange
        givenNextRandomDraw(0.5);
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 1))
                .thenReturn(Optional.of(new AbilityValue(0.5)));

        // Act
        boolean result = abilityService.rollChance(SKILL_TYPE, AbilityType.DOUBLE_DROP_CHANCE, 1);

        // Assert
        assertThat(result)
                .as("a random draw at the probability boundary should not succeed")
                .isFalse();
    }

    @Test
    void rollChance_ShouldRejectNonChanceAbility() {
        // Act
        boolean result = abilityService.rollChance(SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1);

        // Assert
        assertThat(result).as("a multiplier cannot be rolled as a chance").isFalse();
    }

    @Test
    void getXpMultiplier_ShouldReturnConfiguredValueAndDefault() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.XP_MULTIPLIER, 2))
                .thenReturn(Optional.of(new AbilityValue(1.75)));

        // Act
        double configured = abilityService.getXpMultiplier(SKILL_TYPE, 2);
        double fallback = abilityService.getXpMultiplier(SKILL_TYPE, 1);

        // Assert
        assertThat(configured).as("configured multiplier should be used").isEqualTo(1.75);
        assertThat(fallback).as("missing multiplier should use the neutral value").isEqualTo(1.0);
    }

    @Test
    void getCriticalDamage_ShouldReturnConfiguredValueAndDefault() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.CRITICAL_DAMAGE, 2))
                .thenReturn(Optional.of(new AbilityValue(2.5)));

        // Act
        double configured = abilityService.getCriticalDamage(SKILL_TYPE, 2);
        double fallback = abilityService.getCriticalDamage(SKILL_TYPE, 1);

        // Assert
        assertThat(configured).as("critical damage should use the configured multiplier")
                .isEqualTo(2.5);
        assertThat(fallback).as("missing critical damage should use the neutral multiplier")
                .isEqualTo(1.0);
    }

    @Test
    void rollLifesteal_ShouldRespectProbabilityBounds() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.LIFE_STEAL, 1))
                .thenReturn(Optional.of(new AbilityValue(0.0)));
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.LIFE_STEAL, 2))
                .thenReturn(Optional.of(new AbilityValue(1.0)));

        // Act
        boolean impossible = abilityService.rollLifesteal(SKILL_TYPE, 1);
        boolean certain = abilityService.rollLifesteal(SKILL_TYPE, 2);
        boolean missing = abilityService.rollLifesteal(SKILL_TYPE, 3);

        // Assert
        assertThat(impossible).as("zero lifesteal chance should fail").isFalse();
        assertThat(certain).as("certain lifesteal chance should succeed").isTrue();
        assertThat(missing).as("an undefined lifesteal chance should fail").isFalse();
    }

    @Test
    void rollLifesteal_ShouldFailWhenRandomDrawEqualsProbability() {
        // Arrange
        givenNextRandomDraw(0.5);
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.LIFE_STEAL, 1))
                .thenReturn(Optional.of(new AbilityValue(0.5)));

        // Act
        boolean result = abilityService.rollLifesteal(SKILL_TYPE, 1);

        // Assert
        assertThat(result).as("lifesteal should fail at the exact probability boundary").isFalse();
    }

    @Test
    void rollCriticalDamage_ShouldUseCriticalChance() {
        // Arrange
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.CRITICAL_CHANCE, 1))
                .thenReturn(Optional.of(new AbilityValue(0.0)));
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.CRITICAL_CHANCE, 2))
                .thenReturn(Optional.of(new AbilityValue(1.0)));

        // Act
        boolean impossible = abilityService.rollCriticalDamage(SKILL_TYPE, 1);
        boolean certain = abilityService.rollCriticalDamage(SKILL_TYPE, 2);
        boolean missing = abilityService.rollCriticalDamage(SKILL_TYPE, 3);

        // Assert
        assertThat(impossible).as("zero critical chance should fail").isFalse();
        assertThat(certain).as("certain critical chance should succeed").isTrue();
        assertThat(missing).as("an undefined critical chance should fail").isFalse();
    }

    @Test
    void rollCriticalDamage_ShouldFailWhenRandomDrawEqualsProbability() {
        // Arrange
        givenNextRandomDraw(0.5);
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.CRITICAL_CHANCE, 1))
                .thenReturn(Optional.of(new AbilityValue(0.5)));

        // Act
        boolean result = abilityService.rollCriticalDamage(SKILL_TYPE, 1);

        // Assert
        assertThat(result).as("critical chance should fail at the exact probability boundary").isFalse();
    }

    @Test
    void getAbilityValue_ShouldReturnRegistryValueOrEmpty() {
        // Arrange
        AbilityValue configuredValue = new AbilityValue(1.4);
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, AbilityType.XP_MULTIPLIER, 2))
                .thenReturn(Optional.of(configuredValue));

        // Act
        Optional<AbilityValue> configured = abilityService.getAbilityValue(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 2);
        Optional<AbilityValue> missing = abilityService.getAbilityValue(
                SKILL_TYPE, AbilityType.XP_MULTIPLIER, 1);

        // Assert
        assertThat(configured).as("the configured ability value should be returned")
                .contains(configuredValue);
        assertThat(missing).as("a missing ability value should stay absent")
                .isEmpty();
    }

    private void givenAbilityValues(AbilityType abilityType, double before, double after) {
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, abilityType, 1))
                .thenReturn(Optional.of(new AbilityValue(before)));
        when(abilityRegistry.highestApplicableAbility(SKILL_TYPE, abilityType, 2))
                .thenReturn(Optional.of(new AbilityValue(after)));
    }

    private void givenNextRandomDraw(double draw) {
        Random random = mock(Random.class);
        ReflectionTestUtils.setField(abilityService, "random", random);
        when(random.nextDouble()).thenReturn(draw);
    }
}
