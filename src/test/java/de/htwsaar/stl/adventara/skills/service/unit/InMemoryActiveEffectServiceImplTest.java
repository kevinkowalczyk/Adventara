package de.htwsaar.stl.adventara.skills.service.unit;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.InMemoryActiveEffectServiceImpl;
import de.htwsaar.stl.adventara.testsupport.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryActiveEffectServiceImplTest {

    private static final Duration EFFECT_DURATION = Duration.ofSeconds(10);

    private MutableClock clock;
    private InMemoryActiveEffectServiceImpl activeEffects;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        activeEffects = new InMemoryActiveEffectServiceImpl(clock);
    }

    @Test
    void isActive_ShouldBeFalseBeforeActivation() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        boolean active = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(active).as("an effect that was never activated should be inactive").isFalse();
    }

    @Test
    void activate_ShouldRemainActiveUntilExactExpiry() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, EFFECT_DURATION);
        boolean immediately = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(EFFECT_DURATION.minusNanos(1));
        boolean justBeforeExpiry = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofNanos(1));
        boolean atExpiry = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(immediately).as("a newly activated effect should be active").isTrue();
        assertThat(justBeforeExpiry).as("the effect should last until the expiry instant").isTrue();
        assertThat(atExpiry).as("the effect should expire exactly at its deadline").isFalse();
    }

    @Test
    void activate_ShouldResetDurationWhenActivatedAgain() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, EFFECT_DURATION);
        clock.advance(Duration.ofSeconds(9));

        // Act
        activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, EFFECT_DURATION);
        clock.advance(Duration.ofSeconds(2));
        boolean activeAfterOriginalExpiry = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofSeconds(8));
        boolean activeAtNewExpiry = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(activeAfterOriginalExpiry).as("reactivation should replace the old deadline").isTrue();
        assertThat(activeAtNewExpiry).as("the renewed effect should expire at its new deadline").isFalse();
    }

    @Test
    void activate_ShouldKeepPlayersAndAbilityTypesIndependent() {
        // Arrange
        UUID firstPlayerId = UUID.randomUUID();
        UUID secondPlayerId = UUID.randomUUID();

        // Act
        activeEffects.activate(firstPlayerId, AbilityType.SUPER_BREAKER, EFFECT_DURATION);
        boolean matchingEffect = activeEffects.isActive(firstPlayerId, AbilityType.SUPER_BREAKER);
        boolean otherAbility = activeEffects.isActive(firstPlayerId, AbilityType.TREE_FELLER);
        boolean otherPlayer = activeEffects.isActive(secondPlayerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(matchingEffect).as("the activated player and ability should match").isTrue();
        assertThat(otherAbility).as("a different ability should stay inactive").isFalse();
        assertThat(otherPlayer).as("a different player should stay unaffected").isFalse();
    }

    @Test
    void activate_ShouldExpireZeroDurationImmediately() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, Duration.ZERO);

        // Assert
        assertThat(activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER))
                .as("an effect with zero duration should not become active")
                .isFalse();
    }
}
