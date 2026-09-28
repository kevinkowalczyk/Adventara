package de.htwsaar.stl.adventara.skills.service.unit;

import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.adventara.skills.domain.ability.SkillAbility;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.SuperBreakerAbility;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.TreeFellerAbility;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;

class ConcreteAbilityTest {

    private static final int SKILL_LEVEL = 10;

    @ParameterizedTest
    @MethodSource("abilityTypes")
    void ability_ShouldDeclareItsSkillTypeAndActiveDuration(AbilityType abilityType) {
        // Arrange
        AbilityFixture fixture = fixture(abilityType);

        // Act
        SkillType skillType = fixture.ability().skillType();
        Duration activeDuration = fixture.ability().getActiveDuration();

        // Assert
        assertThat(fixture.ability().abilityType()).as("ability identity should match its definition")
                .isEqualTo(abilityType);
        assertThat(skillType).as("ability should belong to its configured skill")
                .isEqualTo(fixture.skillType());
        assertThat(activeDuration).as("the active effect should last fifteen seconds")
                .isEqualTo(Duration.ofSeconds(15));
    }

    @ParameterizedTest
    @MethodSource("abilityTypes")
    void isUnlocked_ShouldRequirePositiveConfiguredValue(AbilityType abilityType) {
        // Arrange
        AbilityFixture fixture = fixture(abilityType);
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, 1))
                .thenReturn(Optional.empty());
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, 2))
                .thenReturn(Optional.of(new AbilityValue(0.0)));
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, 3))
                .thenReturn(Optional.of(new AbilityValue(5.0)));

        // Act
        boolean missing = fixture.ability().isUnlocked(1);
        boolean zero = fixture.ability().isUnlocked(2);
        boolean positive = fixture.ability().isUnlocked(3);

        // Assert
        assertThat(missing).as("an undefined ability should remain locked").isFalse();
        assertThat(zero).as("a zero-valued ability should remain locked").isFalse();
        assertThat(positive).as("a positive ability value should unlock it").isTrue();
    }

    @ParameterizedTest
    @MethodSource("abilityTypes")
    void getCooldown_ShouldPreserveFractionalSeconds(AbilityType abilityType) {
        // Arrange
        AbilityFixture fixture = fixture(abilityType);
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, SKILL_LEVEL))
                .thenReturn(Optional.of(new AbilityValue(1.5)));

        // Act
        Duration cooldown = fixture.ability().getCooldown(SKILL_LEVEL);

        // Assert
        assertThat(cooldown).as("fractional cooldown values should not be truncated")
                .isEqualTo(Duration.ofMillis(1500));
    }

    @ParameterizedTest
    @MethodSource("abilityTypes")
    void getCooldown_ShouldRejectMissingOrNonPositiveValues(AbilityType abilityType) {
        // Arrange
        AbilityFixture fixture = fixture(abilityType);
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, 1))
                .thenReturn(Optional.empty());
        when(fixture.abilityService().getAbilityValue(fixture.skillType(), abilityType, 2))
                .thenReturn(Optional.of(new AbilityValue(0.0)));

        // Act
        Throwable missing = catchThrowable(() -> fixture.ability().getCooldown(1));
        Throwable zero = catchThrowable(() -> fixture.ability().getCooldown(2));

        // Assert
        assertThat(missing).as("a missing cooldown should be rejected")
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(zero).as("a zero cooldown should be rejected")
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @MethodSource("abilityTypes")
    void activate_ShouldStartTheCorrectEffect(AbilityType abilityType) {
        // Arrange
        AbilityFixture fixture = fixture(abilityType);
        UUID playerId = UUID.randomUUID();

        // Act
        fixture.ability().activate(playerId);

        // Assert
        verify(fixture.activeEffectService()).activate(playerId, abilityType, Duration.ofSeconds(15));
    }

    private static Stream<AbilityType> abilityTypes() {
        return Stream.of(AbilityType.TREE_FELLER, AbilityType.SUPER_BREAKER);
    }

    /** Creates either ability with isolated collaborators for identical behavior checks. */
    private AbilityFixture fixture(AbilityType abilityType) {
        AbilityService abilityService = mock(AbilityService.class);
        ActiveEffectService activeEffectService = mock(ActiveEffectService.class);
        return switch (abilityType) {
            case TREE_FELLER -> new AbilityFixture(
                    new TreeFellerAbility(abilityService, activeEffectService),
                    SkillType.WOODCUTTING, abilityService, activeEffectService);
            case SUPER_BREAKER -> new AbilityFixture(
                    new SuperBreakerAbility(abilityService, activeEffectService),
                    SkillType.MINING, abilityService, activeEffectService);
            default -> throw new IllegalArgumentException("Unsupported ability: " + abilityType);
        };
    }

    private record AbilityFixture(
            SkillAbility ability,
            SkillType skillType,
            AbilityService abilityService,
            ActiveEffectService activeEffectService
    ) {
    }
}
