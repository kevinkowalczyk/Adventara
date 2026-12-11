package io.github.kevinkowalczyk.adventara.skills.infrastructure.ability;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ActiveAbilityEffectStoreIntegrationTest {

    private final ActiveAbilityEffectStore effects =
            new InMemoryActiveAbilityEffectStore(new MutableClock(Instant.parse("2026-10-05T12:00:00Z")));

    @Nested
    class Activate {

        @Test
        void isIndependentForEachPlayer() {
            // Arrange
            UUID firstPlayer = UUID.randomUUID();
            UUID secondPlayer = UUID.randomUUID();

            // Act
            effects.activate(firstPlayer, AbilityType.SUPER_BREAKER, Duration.ofMinutes(1));

            // Assert
            assertThat(effects.isActive(firstPlayer, AbilityType.SUPER_BREAKER)).isTrue();
            assertThat(effects.isActive(secondPlayer, AbilityType.SUPER_BREAKER)).isFalse();
        }

        @Test
        void activatesAValidAbility() {
            // Arrange
            UUID player = UUID.randomUUID();
            Duration duration = Duration.ofMinutes(1);

            // Act
            effects.activate(player, AbilityType.SUPER_BREAKER, duration);

            // Assert
            assertThat(effects.isActive(player, AbilityType.SUPER_BREAKER)).isTrue();
        }
    }

    @Nested
    class IsActive {

        @Test
        void returnsFalseWhenTheAbilityIsNotActive() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            boolean active = effects.isActive(player, AbilityType.SUPER_BREAKER);

            // Assert
            assertThat(active).isFalse();
        }
    }
}
