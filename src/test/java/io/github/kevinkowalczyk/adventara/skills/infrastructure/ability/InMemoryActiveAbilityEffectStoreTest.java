package io.github.kevinkowalczyk.adventara.skills.infrastructure.ability;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.testsupport.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryActiveAbilityEffectStoreTest {

    private static final Duration EFFECT_DURATION = Duration.ofSeconds(10);

    private MutableClock clock;
    private InMemoryActiveAbilityEffectStore activeEffects;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        activeEffects = new InMemoryActiveAbilityEffectStore(clock);
    }

    @Nested
    class LongestDuration {

        @Test
        void isZeroForAnUnknownPlayer() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act
            Duration remaining = activeEffects.longestDuration(playerId);

            // Assert
            assertThat(remaining).as("an unknown player should not delay cleanup").isZero();
        }

        @Test
        void choosesTheLatestExpiryRatherThanTheLargestOriginalDuration() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(30));
            clock.advance(Duration.ofSeconds(25));
            activeEffects.activate(playerId, AbilityType.TREE_FELLER, Duration.ofSeconds(10));

            // Act
            Duration remaining = activeEffects.longestDuration(playerId);
            Duration otherPlayer = activeEffects.longestDuration(UUID.randomUUID());

            // Assert
            assertThat(remaining).as("the newer ten-second entry expires after the older thirty-second entry")
                    .isEqualTo(Duration.ofSeconds(10));
            assertThat(otherPlayer)
                    .as("another player's state should not affect the result").isZero();
        }

        @Test
        void isZeroAtAndAfterTheLastExpiry() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(10));
            clock.advance(Duration.ofSeconds(10));

            // Act
            Duration atExpiry = activeEffects.longestDuration(playerId);
            clock.advance(Duration.ofSeconds(1));
            Duration afterExpiry = activeEffects.longestDuration(playerId);

            // Assert
            assertThat(atExpiry).as("expired state should allow immediate cleanup").isZero();
            assertThat(afterExpiry).as("remaining cleanup delay should never be negative").isZero();
        }
    }

    @Nested
    class Remove {

        @Test
        void clearsEveryAbilityForOnlyTheSelectedPlayer() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            UUID otherPlayerId = UUID.randomUUID();
            activeEffects.activate(playerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(10));
            activeEffects.activate(playerId, AbilityType.TREE_FELLER, Duration.ofSeconds(20));
            activeEffects.activate(otherPlayerId, AbilityType.SUPER_BREAKER, Duration.ofSeconds(30));

            // Act
            activeEffects.remove(playerId);
            activeEffects.remove(playerId);
            activeEffects.remove(UUID.randomUUID());

            // Assert
            assertThat(activeEffects.longestDuration(playerId)).as("all entries for the removed player should be gone").isZero();
            assertThat(activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER)).as("removal should clear the selected player's ability state").isFalse();
            assertThat(activeEffects.longestDuration(otherPlayerId))
                    .as("other players should retain their ability state").isEqualTo(Duration.ofSeconds(30));
        }
    }

    @Nested
    class IsActive {

        @Test
        void isFalseBeforeActivation() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act
            boolean active = activeEffects.isActive(playerId, AbilityType.SUPER_BREAKER);

            // Assert
            assertThat(active).as("an effect that was never activated should be inactive").isFalse();
        }
    }

    @Nested
    class Activate {

        @Test
        void remainsActiveUntilExactExpiry() {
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
        void resetsDurationWhenActivatedAgain() {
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
        void keepsPlayersAndAbilityTypesIndependent() {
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
        void expiresZeroDurationImmediately() {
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
}
