package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectResult;
import io.github.kevinkowalczyk.adventara.skills.application.model.PassiveEffectStatus;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.PassiveEffectPort;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PassiveAbilityServiceTest {

    private static final UUID PLAYER = UUID.fromString("c6b7629d-ced9-4a63-8b7a-e52019aa15f0");

    @Nested
    class ThresholdSelection {

        @Test
        void submitsTheHighestReachedThresholdForEachAbility() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH,
                            levels(1, 1.0, 5, 1.2, 10, 1.5)),
                    definition(SkillType.MINING, AbilityType.ATTACK_DAMAGE,
                            levels(3, 1.1, 8, 1.4)),
                    definition(SkillType.WOODCUTTING, AbilityType.AUTO_PLANT_SAPLING,
                            levels(1, 0.25))),
                    port);

            // Act
            Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes =
                    service.applyEffects(PLAYER, SkillType.MINING, 7);

            // Assert
            assertThat(port.calls).containsExactly(
                    new EffectAssignment(PLAYER, AbilityType.MAX_HEALTH, new AbilityValue(1.2)),
                    new EffectAssignment(PLAYER, AbilityType.ATTACK_DAMAGE, new AbilityValue(1.1)));
            assertThatThrownBy(() -> outcomes.put(AbilityType.XP_MULTIPLIER, null))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void submitsNothingWhenNoAbilityThresholdApplies() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.2))), port);

            // Act
            var belowFirstThreshold = service.applyEffects(PLAYER, SkillType.MINING, 0);
            var undefinedSkill = service.applyEffects(PLAYER, SkillType.COMBAT, 20);

            // Assert
            assertThat(belowFirstThreshold).isEmpty();
            assertThat(undefinedSkill).isEmpty();
            assertThat(port.calls).isEmpty();
        }

        @Test
        void usesTheReachedThresholdEvenWhenTheNewValueIsLower() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.WOODCUTTING, AbilityType.TREE_FELLER,
                            levels(1, 60.0, 5, 30.0, 10, 20.0))), port);

            // Act
            service.applyEffects(PLAYER, SkillType.WOODCUTTING, 7);

            // Assert
            assertThat(port.calls).containsExactly(
                    new EffectAssignment(PLAYER, AbilityType.TREE_FELLER, new AbilityValue(30.0)));
        }
    }

    @Nested
    class Outcomes {

        @Test
        void waitsForTheActualPortOutcomeInsteadOfAssumingScheduledWorkSucceeded() {
            // Arrange
            CompletableFuture<PassiveEffectResult> pending = new CompletableFuture<>();
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.COMBAT, AbilityType.MAX_HEALTH, levels(1, 1.25))),
                    (playerId, ability, value) -> pending);

            // Act
            CompletionStage<PassiveEffectResult> outcome = service
                    .applyEffects(PLAYER, SkillType.COMBAT, 5).get(AbilityType.MAX_HEALTH);

            // Assert
            assertThat(outcome.toCompletableFuture().isDone()).isFalse();
            pending.complete(PassiveEffectResult.playerUnavailable());
            assertThat(outcome.toCompletableFuture().join().status())
                    .isEqualTo(PassiveEffectStatus.PLAYER_UNAVAILABLE);
        }

        @Test
        void submitsEverySelectedAbilityAndReturnsImmutableOutcomes() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            port.resultFor(AbilityType.ATTACK_DAMAGE, PassiveEffectResult.unsupported());
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.25)),
                    definition(SkillType.MINING, AbilityType.ATTACK_DAMAGE, levels(1, 1.5))), port);

            // Act
            Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes =
                    service.applyEffects(PLAYER, SkillType.MINING, 5);

            // Assert
            assertThat(port.calls).containsExactly(
                    new EffectAssignment(PLAYER, AbilityType.MAX_HEALTH, new AbilityValue(1.25)),
                    new EffectAssignment(PLAYER, AbilityType.ATTACK_DAMAGE, new AbilityValue(1.5)));
            assertThat(outcomes.keySet()).containsExactly(
                    AbilityType.MAX_HEALTH, AbilityType.ATTACK_DAMAGE);
            assertThat(outcomes.get(AbilityType.MAX_HEALTH).toCompletableFuture().join().status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
            assertThat(outcomes.get(AbilityType.ATTACK_DAMAGE).toCompletableFuture().join().status())
                    .isEqualTo(PassiveEffectStatus.UNSUPPORTED);
            assertThatThrownBy(() -> outcomes.clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Failures {

        @Test
        void reportsPortErrorsPerAbilityAndContinues() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            port.throwFor(AbilityType.MAX_HEALTH, new IllegalStateException("scheduler rejected"));
            port.failFor(AbilityType.ATTACK_DAMAGE, new IllegalArgumentException("player retired"));
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.1)),
                    definition(SkillType.MINING, AbilityType.ATTACK_DAMAGE, levels(1, 1.2)),
                    definition(SkillType.MINING, AbilityType.XP_MULTIPLIER, levels(1, 2.0))), port);

            // Act
            Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes =
                    service.applyEffects(PLAYER, SkillType.MINING, 1);

            // Assert
            assertThat(port.calls).hasSize(3);
            assertThat(result(outcomes, AbilityType.MAX_HEALTH))
                    .isEqualTo(PassiveEffectResult.failed("scheduler rejected"));
            assertThat(result(outcomes, AbilityType.ATTACK_DAMAGE))
                    .isEqualTo(PassiveEffectResult.failed("player retired"));
            assertThat(result(outcomes, AbilityType.XP_MULTIPLIER).status())
                    .isEqualTo(PassiveEffectStatus.APPLIED);
        }

        @Test
        void reportsNullPortStageAndResultAsFailures() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            port.returnNullFor(AbilityType.MAX_HEALTH);
            port.returnNullResultFor(AbilityType.ATTACK_DAMAGE);
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.1)),
                    definition(SkillType.MINING, AbilityType.ATTACK_DAMAGE, levels(1, 1.2))), port);

            // Act
            Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes =
                    service.applyEffects(PLAYER, SkillType.MINING, 1);

            // Assert
            assertThat(result(outcomes, AbilityType.MAX_HEALTH).status())
                    .isEqualTo(PassiveEffectStatus.FAILED);
            assertThat(result(outcomes, AbilityType.ATTACK_DAMAGE).status())
                    .isEqualTo(PassiveEffectStatus.FAILED);
        }
    }

    @Nested
    class DesiredState {

        @Test
        void replacesDesiredStateWhenTheSameValueIsAppliedAgain() {
            // Arrange
            RecordingEffectPort port = new RecordingEffectPort();
            PassiveAbilityService service = new PassiveAbilityService(List.of(
                    definition(SkillType.MINING, AbilityType.MAX_HEALTH, levels(1, 1.25))), port);

            // Act
            service.applyEffects(PLAYER, SkillType.MINING, 8);
            Map<AbilityType, AbilityValue> firstState = Map.copyOf(port.desiredState);
            service.applyEffects(PLAYER, SkillType.MINING, 8);

            // Assert
            assertThat(port.desiredState).isEqualTo(firstState);
            assertThat(port.desiredState).containsEntry(AbilityType.MAX_HEALTH, new AbilityValue(1.25));
            assertThat(port.calls).hasSize(2);
        }
    }

    private static PassiveEffectResult result(
            Map<AbilityType, CompletionStage<PassiveEffectResult>> outcomes, AbilityType type) {
        return outcomes.get(type).toCompletableFuture().join();
    }

    private static AbilityDefinition definition(
            SkillType skill, AbilityType ability, NavigableMap<Integer, AbilityValue> levels) {
        return new AbilityDefinition(skill, ability, levels);
    }

    private static NavigableMap<Integer, AbilityValue> levels(double... thresholdValues) {
        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
        for (int index = 0; index < thresholdValues.length; index += 2) {
            levels.put((int) thresholdValues[index], new AbilityValue(thresholdValues[index + 1]));
        }
        return levels;
    }

    private record EffectAssignment(UUID player, AbilityType ability, AbilityValue value) {
    }

    private static final class RecordingEffectPort implements PassiveEffectPort {

        private final List<EffectAssignment> calls = new ArrayList<>();
        private final Map<AbilityType, AbilityValue> desiredState =
                new EnumMap<>(AbilityType.class);
        private final Map<AbilityType, PassiveEffectResult> results =
                new EnumMap<>(AbilityType.class);
        private final Map<AbilityType, RuntimeException> thrownFailures =
                new EnumMap<>(AbilityType.class);
        private final Map<AbilityType, Throwable> stageFailures = new EnumMap<>(AbilityType.class);
        private final List<AbilityType> nullStages = new ArrayList<>();
        private final List<AbilityType> nullResults = new ArrayList<>();

        @Override
        public CompletionStage<PassiveEffectResult> apply(
                UUID player, AbilityType ability, AbilityValue value) {
            calls.add(new EffectAssignment(player, ability, value));
            desiredState.put(ability, value);
            RuntimeException thrownFailure = thrownFailures.get(ability);
            if (thrownFailure != null) {
                throw thrownFailure;
            }
            if (nullStages.contains(ability)) {
                return null;
            }
            if (nullResults.contains(ability)) {
                return CompletableFuture.completedFuture(null);
            }
            Throwable stageFailure = stageFailures.get(ability);
            if (stageFailure != null) {
                return CompletableFuture.failedFuture(stageFailure);
            }
            return CompletableFuture.completedFuture(
                    results.getOrDefault(ability, PassiveEffectResult.applied()));
        }

        private void resultFor(AbilityType ability, PassiveEffectResult result) {
            results.put(ability, result);
        }

        private void throwFor(AbilityType ability, RuntimeException failure) {
            thrownFailures.put(ability, failure);
        }

        private void failFor(AbilityType ability, Throwable failure) {
            stageFailures.put(ability, failure);
        }

        private void returnNullFor(AbilityType ability) {
            nullStages.add(ability);
        }

        private void returnNullResultFor(AbilityType ability) {
            nullResults.add(ability);
        }
    }
}
