package de.htwsaar.stl.adventara.skills.service.unit;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.infrastructure.ability.cooldown.InMemoryCooldownServiceImpl;
import de.htwsaar.stl.adventara.testsupport.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCooldownServiceImplTest {

    private static final Duration COOLDOWN = Duration.ofSeconds(10);

    private MutableClock clock;
    private InMemoryCooldownServiceImpl cooldowns;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        cooldowns = new InMemoryCooldownServiceImpl(clock);
    }


    @Test
    void longestDuration_ShouldBeZeroForAnUnknownPlayer() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        Duration remaining = cooldowns.longestDuration(playerId);

        // Assert
        assertThat(remaining).as("an unknown player should not delay cleanup").isZero();
    }

    @Test
    void longestDuration_ShouldChooseTheLatestExpiryRatherThanTheLargestOriginalDuration() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(30));
        clock.advance(Duration.ofSeconds(25));
        cooldowns.trigger(playerId, AbilityType.TREE_FELLER, Duration.ofSeconds(10));

        // Act
        Duration remaining = cooldowns.longestDuration(playerId);

        // Assert
        assertThat(remaining).as("the newer ten-second entry expires after the older thirty-second entry")
                .isEqualTo(Duration.ofSeconds(10));
        assertThat(cooldowns.longestDuration(UUID.randomUUID()))
                .as("another player's state should not affect the result").isZero();
    }

    @Test
    void longestDuration_ShouldBeZeroAtAndAfterTheLastExpiry() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(10));
        clock.advance(Duration.ofSeconds(10));

        // Act
        Duration atExpiry = cooldowns.longestDuration(playerId);
        clock.advance(Duration.ofSeconds(1));
        Duration afterExpiry = cooldowns.longestDuration(playerId);

        // Assert
        assertThat(atExpiry).as("expired state should allow immediate cleanup").isZero();
        assertThat(afterExpiry).as("remaining cleanup delay should never be negative").isZero();
    }

    @Test
    void remove_ShouldClearEveryAbilityForOnlyTheSelectedPlayer() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        UUID otherPlayerId = UUID.randomUUID();
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(10));
        cooldowns.trigger(playerId, AbilityType.TREE_FELLER, Duration.ofSeconds(20));
        cooldowns.trigger(otherPlayerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(30));

        // Act
        cooldowns.remove(playerId);
        cooldowns.remove(playerId);
        cooldowns.remove(UUID.randomUUID());

        // Assert
        assertThat(cooldowns.longestDuration(playerId)).as("all entries for the removed player should be gone").isZero();
        assertThat(cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER)).as("removal should clear the selected player's ability state").isTrue();
        assertThat(cooldowns.longestDuration(otherPlayerId))
                .as("other players should retain their ability state").isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void getRemaining_ShouldBeZeroWhenNoCooldownExists() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        Duration remaining = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);
        boolean available = cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(remaining).as("an unused ability should have no remaining cooldown").isZero();
        assertThat(available).as("an unused ability should be available").isTrue();
    }

    @Test
    void trigger_ShouldCountDownAndBecomeAvailableAtExactExpiry() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, COOLDOWN);
        Duration immediately = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofSeconds(4));
        Duration afterFourSeconds = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);
        boolean availableDuringCooldown = cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofSeconds(6));
        Duration atExpiry = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);
        boolean availableAtExpiry = cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER);
        clock.advance(Duration.ofSeconds(1));
        Duration afterExpiry = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(immediately).as("the entire cooldown should remain at activation").isEqualTo(COOLDOWN);
        assertThat(afterFourSeconds).as("elapsed time should reduce the remaining cooldown")
                .isEqualTo(Duration.ofSeconds(6));
        assertThat(availableDuringCooldown).as("the ability should be blocked during cooldown").isFalse();
        assertThat(atExpiry).as("remaining duration should be zero at expiry").isZero();
        assertThat(availableAtExpiry).as("the ability should be available at expiry").isTrue();
        assertThat(afterExpiry).as("remaining duration must not become negative").isZero();
    }

    @Test
    void trigger_ShouldResetAnExistingCooldown() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, COOLDOWN);
        clock.advance(Duration.ofSeconds(9));

        // Act
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, COOLDOWN);
        clock.advance(Duration.ofSeconds(2));
        Duration remaining = cooldowns.getRemaining(playerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(remaining).as("a second trigger should restart the cooldown")
                .isEqualTo(Duration.ofSeconds(8));
    }

    @Test
    void trigger_ShouldKeepPlayersAndAbilitiesIndependent() {
        // Arrange
        UUID firstPlayerId = UUID.randomUUID();
        UUID secondPlayerId = UUID.randomUUID();

        // Act
        cooldowns.trigger(firstPlayerId, AbilityType.SUPER_BREAKER, COOLDOWN);
        Duration matching = cooldowns.getRemaining(firstPlayerId, AbilityType.SUPER_BREAKER);
        Duration otherAbility = cooldowns.getRemaining(firstPlayerId, AbilityType.TREE_FELLER);
        Duration otherPlayer = cooldowns.getRemaining(secondPlayerId, AbilityType.SUPER_BREAKER);

        // Assert
        assertThat(matching).as("the triggered cooldown should apply to its player and ability")
                .isEqualTo(COOLDOWN);
        assertThat(otherAbility).as("other abilities should remain available").isZero();
        assertThat(otherPlayer).as("other players should remain available").isZero();
    }

    @Test
    void trigger_ShouldLeaveZeroDurationAbilityAvailable() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, Duration.ZERO);

        // Assert
        assertThat(cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER))
                .as("a zero-duration cooldown should not block activation")
                .isTrue();
    }
}
