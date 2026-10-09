package de.htwsaar.stl.adventara.skills.infrastructure.ability.passive;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.skills.application.passive.PassiveAbilityServiceImpl;
import de.htwsaar.stl.adventara.skills.application.passive.PassiveEffectResult;
import de.htwsaar.stl.adventara.skills.application.port.PassiveEffectPort;
import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.junit.jupiter.api.Test;

class AbilityApplierTest {

    private final UUID player = UUID.randomUUID();
    private final EventBus eventBus = new EventBus();
    private final RecordingEffectPort effectPort = new RecordingEffectPort();
    private final PassiveAbilityServiceImpl service = new PassiveAbilityServiceImpl(List.of(
            new AbilityDefinition(SkillType.COMBAT, AbilityType.MAX_HEALTH,
                    new TreeMap<>(Map.of(1, new AbilityValue(1.0), 5, new AbilityValue(1.25))))),
            effectPort);
    private final AbilityApplier applier = new AbilityApplier(eventBus, service);

    @Test
    void onLevelUp_ShouldDelegateTheNewLevelWithoutAccessingBukkit() {
        // Arrange
        applier.init();

        // Act
        eventBus.post(new LevelUpEvent(player, SkillType.COMBAT, 4, 5));

        // Assert
        assertThat(effectPort.calls).containsExactly(
                new Assignment(player, AbilityType.MAX_HEALTH, new AbilityValue(1.25)));
    }

    @Test
    void destroy_ShouldRemoveTheEventBinding() {
        // Arrange
        applier.init();
        applier.destroy();

        // Act
        eventBus.post(new LevelUpEvent(player, SkillType.COMBAT, 4, 5));

        // Assert
        assertThat(effectPort.calls).isEmpty();
    }

    @Test
    void onLevelUp_ShouldAcceptEventsFromBackgroundPublishers() {
        // Arrange
        applier.init();

        // Act
        CompletableFuture.runAsync(() -> eventBus.post(
                new LevelUpEvent(player, SkillType.COMBAT, 4, 5))).join();

        // Assert
        assertThat(effectPort.calls).containsExactly(
                new Assignment(player, AbilityType.MAX_HEALTH, new AbilityValue(1.25)));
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
