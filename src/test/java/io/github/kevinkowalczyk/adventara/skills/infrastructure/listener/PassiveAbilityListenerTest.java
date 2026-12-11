package io.github.kevinkowalczyk.adventara.skills.infrastructure.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.application.service.PassiveAbilityService;
import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.PassiveEffectPort;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PassiveAbilityListenerTest {

    private final UUID player = UUID.randomUUID();
    private final EventBus eventBus = new EventBus();
    private final RecordingEffectPort effectPort = new RecordingEffectPort();
    private final PassiveAbilityService service = new PassiveAbilityService(List.of(
            new AbilityDefinition(SkillType.COMBAT, AbilityType.MAX_HEALTH,
                    new TreeMap<>(Map.of(1, new AbilityValue(1.0), 5, new AbilityValue(1.25))))),
            effectPort);
    private final PassiveAbilityListener applier = new PassiveAbilityListener(mock(DomainEventSubscriptions.class), service);

    @AfterEach
    void tearDown() {
        eventBus.unregister(applier);
    }

    @Nested
    class OnLevelUp {

        @Test
        void delegatesTheNewLevelWithoutAccessingBukkit() {
            // Arrange
            eventBus.register(applier);

            // Act
            eventBus.post(new LevelUpEvent(player, SkillType.COMBAT, 4, 5));

            // Assert
            assertThat(effectPort.calls).containsExactly(
                    new Assignment(player, AbilityType.MAX_HEALTH, new AbilityValue(1.25)));
        }

        @Test
        void acceptsEventsFromBackgroundPublishers() {
            // Arrange
            eventBus.register(applier);

            // Act
            CompletableFuture.runAsync(() -> eventBus.post(
                    new LevelUpEvent(player, SkillType.COMBAT, 4, 5))).join();

            // Assert
            assertThat(effectPort.calls).containsExactly(
                    new Assignment(player, AbilityType.MAX_HEALTH, new AbilityValue(1.25)));
        }
    }

    @Nested
    class Registration {

        @Test
        void unregisteringRemovesTheEventBinding() {
            // Arrange
            eventBus.register(applier);
            eventBus.unregister(applier);

            // Act
            eventBus.post(new LevelUpEvent(player, SkillType.COMBAT, 4, 5));

            // Assert
            assertThat(effectPort.calls).isEmpty();
        }
    }

    private record Assignment(UUID playerId, AbilityType ability, AbilityValue value) {
    }

    private static class RecordingEffectPort implements PassiveEffectPort {
        private final List<Assignment> calls = new ArrayList<>();

        @Override
        public CompletionStage<PassiveEffectResult> apply(
                UUID playerId, AbilityType ability, AbilityValue value) {
            calls.add(new Assignment(playerId, ability, value));
            return CompletableFuture.completedStage(PassiveEffectResult.applied());
        }
    }
}
