package io.github.kevinkowalczyk.adventara.skills.infrastructure.ability;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.ActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class ActiveAbilityEffectStoreIntegrationTest {

    @Autowired
    ActiveAbilityEffectStore effectService;

    @Test
    public void activatingAbility_ShouldBeIndependent_ForDifferentPlayers() {
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();

        effectService.activate(
                firstPlayer,
                AbilityType.SUPER_BREAKER,
                Duration.ofMinutes(1)
        );

        assertThat(effectService.isActive(
                firstPlayer,
                AbilityType.SUPER_BREAKER
        )).isTrue();

        assertThat(effectService.isActive(
                secondPlayer,
                AbilityType.SUPER_BREAKER
        )).isFalse();
    }

    @Test
    public void activatingAbility_ShouldActivate_WhenAbilityIsValid() {
        UUID player = UUID.randomUUID();
        Duration duration = Duration.ofMinutes(1);

        effectService.activate(player, AbilityType.SUPER_BREAKER, duration);

        assertThat(effectService.isActive(
                player,
                AbilityType.SUPER_BREAKER)
        ).isTrue();
    }

    @Test
    public void checkingAbility_ShouldReturnFalse_WhenAbilityIsNotActive() {
        UUID player = UUID.randomUUID();

        assertThat(effectService.isActive(
                player,
                AbilityType.SUPER_BREAKER
        )).isFalse();
    }

}