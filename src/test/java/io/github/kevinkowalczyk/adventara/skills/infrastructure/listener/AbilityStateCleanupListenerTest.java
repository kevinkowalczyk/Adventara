package io.github.kevinkowalczyk.adventara.skills.infrastructure.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.application.service.AbilityActivationService;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryAbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.ability.InMemoryActiveAbilityEffectStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemorySkillStore;
import io.github.kevinkowalczyk.adventara.testsupport.MutableClock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Uses real time-based stores and a captured scheduler so leave/rejoin races need no sleeps. */
class AbilityStateCleanupListenerTest {

    private final UUID playerId = UUID.randomUUID();
    private MutableClock clock;
    private InMemoryAbilityCooldownStore cooldowns;
    private InMemoryActiveAbilityEffectStore effects;
    private PlatformTaskScheduler scheduler;
    private EventBus events;
    private AbilityStateCleanupListener cleanup;
    private AbilityActivationService abilityState;
    private InMemorySkillStore skills;
    private List<PlannedTask> tasks;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        cooldowns = spy(new InMemoryAbilityCooldownStore(clock));
        effects = spy(new InMemoryActiveAbilityEffectStore(clock));
        events = new EventBus();
        tasks = new ArrayList<>();
        scheduler = mock(PlatformTaskScheduler.class);
        when(scheduler.scheduleAsync(any(Duration.class), any(Runnable.class))).thenAnswer(call -> {
            TaskHandle handle = mock(TaskHandle.class);
            Duration duration = call.getArgument(0);
            tasks.add(new PlannedTask(call.getArgument(1), clock.instant().plus(duration), handle));
            return handle;
        });
        skills = new InMemorySkillStore();
        abilityState = new AbilityActivationService(
                List.of(new AbilityDefinition(SkillType.MINING, AbilityType.SUPER_BREAKER,
                        new java.util.TreeMap<>(Map.of(1, new AbilityValue(30.0))))),
                skills, cooldowns, effects, new GreenrobotDomainEventPublisher(events));
        cleanup = new AbilityStateCleanupListener(
                scheduler, abilityState, mock(DomainEventSubscriptions.class));
        events.register(cleanup);
    }

    @AfterEach
    void tearDown() {
        events.unregister(cleanup);
    }

    @Nested
    class Leave {

        @ParameterizedTest
        @CsvSource({"30,10,30", "10,30,30", "10,10,10", "0,10,10", "10,0,10", "0,0,0"})
        void schedulesAfterTheLongestRemainingState(long cooldown, long effect, long expectedDelay) {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(cooldown), Duration.ofSeconds(effect));

            // Act
            events.post(new PlayerLeftEvent(playerId));

            // Assert
            assertThat(tasks).as("one cleanup task should cover both stores").hasSize(1);
            assertThat(tasks.getFirst().deadline()).as("cleanup must wait for the later expiry")
                    .isEqualTo(clock.instant().plusSeconds(expectedDelay));
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
        }

        @Test
        void usesRemainingTimeAndKeepsSubMillisecondPrecision() {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            clock.advance(Duration.ofSeconds(10).minusNanos(1));

            // Act
            events.post(new PlayerLeftEvent(playerId));

            // Assert
            assertThat(tasks.getFirst().deadline()).as("the final nanosecond must not be truncated")
                    .isEqualTo(clock.instant().plusNanos(1));
        }

        @Test
        void replacesTheOldTaskWithoutDeletingNewState() {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            events.post(new PlayerLeftEvent(playerId));
            events.post(new PlayerJoinedEvent(playerId));
            givenActiveState(playerId, Duration.ofSeconds(30), Duration.ofSeconds(20));

            // Act
            events.post(new PlayerLeftEvent(playerId));
            tasks.getFirst().command().run();

            // Assert
            assertThat(tasks).as("the next leave should get a new task").hasSize(2);
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());

            // Act
            advanceAndRun(Duration.ofSeconds(30));

            // Assert
            verify(cooldowns).remove(playerId);
            verify(effects).remove(playerId);
        }

        @Test
        void cancelsThePreviousTaskOnDuplicateLeave() {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            events.post(new PlayerLeftEvent(playerId));

            // Act
            events.post(new PlayerLeftEvent(playerId));
            tasks.getFirst().command().run();

            // Assert
            verify(tasks.getFirst().future()).cancel();
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
        }
    }

    @Nested
    class Expiry {

        @Test
        void removesBothStoresAtExpiryAndOnlyOnce() {
            // Arrange
            givenOfflinePlayerWithActiveState(playerId, Duration.ofSeconds(30), Duration.ofSeconds(10));

            // Act
            advanceAndRun(Duration.ofSeconds(30).minusNanos(1));

            // Assert
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());

            // Act
            advanceAndRun(Duration.ofNanos(1));
            tasks.getFirst().command().run();

            // Assert
            verify(cooldowns, times(1)).remove(playerId);
            verify(effects, times(1)).remove(playerId);
        }

        @Test
        void cleanupFailureStillAttemptsTheOtherStoreAndAllowsFutureTasks() {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            doThrow(new IllegalStateException("cooldown store unavailable")).when(cooldowns).remove(playerId);
            events.post(new PlayerLeftEvent(playerId));

            // Act
            advanceAndRun(Duration.ofSeconds(10));
            events.post(new PlayerLeftEvent(playerId));

            // Assert
            verify(effects).remove(playerId);

            assertThat(tasks)
                    .as("a failed removal should not prevent another leave task")
                    .hasSize(2);
        }

        @Test
        void expiredStateIsCleanedImmediatelyWithoutRetainingTheTask() {
            // Arrange
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            clock.advance(Duration.ofSeconds(10));

            // Act
            events.post(new PlayerLeftEvent(playerId));
            advanceAndRun(Duration.ZERO);
            events.post(new PlayerJoinedEvent(playerId));

            // Assert
            assertThat(tasks.getFirst().deadline())
                    .as("already expired state needs no additional delay")
                    .isEqualTo(clock.instant());
            verify(cooldowns).remove(playerId);
            verify(effects).remove(playerId);
            verify(tasks.getFirst().future(), never()).cancel();
        }

        @Test
        void activeEffectRemovalFailureDoesNotEscapeTheScheduledCallback() {
            // Arrange
            events.post(new PlayerLeftEvent(playerId));
            doThrow(new IllegalStateException("effect store unavailable")).when(effects).remove(playerId);

            // Act
            advanceAndRun(Duration.ZERO);
            events.post(new PlayerJoinedEvent(playerId));

            // Assert
            verify(cooldowns).remove(playerId);
            verify(effects).remove(playerId);
            verify(tasks.getFirst().future(), never()).cancel();
        }
    }

    @Nested
    class Rejoin {

        @Test
        void cancelsCleanupAndIgnoresAnAlreadyQueuedCallback() {
            // Arrange
            givenOfflinePlayerWithActiveState(playerId, Duration.ofSeconds(30), Duration.ofSeconds(10));

            // Act
            events.post(new PlayerJoinedEvent(playerId));
            tasks.getFirst().command().run();

            // Assert
            verify(tasks.getFirst().future()).cancel();
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
            assertThat(cooldowns.isAvailable(playerId, AbilityType.SUPER_BREAKER))
                    .as("rejoining should preserve an unexpired cooldown")
                    .isFalse();
            assertThat(effects.isActive(playerId, AbilityType.SUPER_BREAKER))
                    .as("rejoining should preserve an unexpired effect")
                    .isTrue();
        }

        @Test
        void doesNotCancelAnotherPlayersCleanup() {
            // Arrange
            UUID otherPlayerId = UUID.randomUUID();
            givenActiveState(playerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            givenActiveState(otherPlayerId, Duration.ofSeconds(10), Duration.ofSeconds(5));
            events.post(new PlayerLeftEvent(playerId));
            events.post(new PlayerLeftEvent(otherPlayerId));

            // Act
            events.post(new PlayerJoinedEvent(playerId));
            advanceAndRun(Duration.ofSeconds(10));

            // Assert
            verify(cooldowns, never()).remove(playerId);
            verify(effects, never()).remove(playerId);
            verify(cooldowns).remove(otherPlayerId);
            verify(effects).remove(otherPlayerId);
        }

        @Test
        void withoutLeaveCreatesNoTasksOrClearsState() {
            // Act
            events.post(new PlayerJoinedEvent(playerId));

            // Assert
            assertThat(tasks).as("a join without pending cleanup should be harmless").isEmpty();
            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
        }

        @Test
        void keepsActivationBlockedUntilTheOriginalCooldownExpires() {
            // Arrange
            skills.put(playerId, new Skill(50, 0, SkillType.MINING));
            AbilityActivationService activation = abilityState;
            activation.activate(playerId, AbilityType.SUPER_BREAKER);
            events.post(new PlayerLeftEvent(playerId));

            // Act
            clock.advance(Duration.ofSeconds(5));
            events.post(new PlayerJoinedEvent(playerId));
            tasks.getFirst().command().run();
            ActivationResult duringCooldown =
                    activation.activate(playerId, AbilityType.SUPER_BREAKER).result();
            clock.advance(Duration.ofSeconds(25));
            ActivationResult atExpiry =
                    activation.activate(playerId, AbilityType.SUPER_BREAKER).result();

            // Assert
            assertThat(duringCooldown)
                    .as("relogging must not bypass an active cooldown")
                    .isEqualTo(ActivationResult.ON_COOLDOWN);
            assertThat(atExpiry)
                    .as("the ability should become usable at its original expiry")
                    .isEqualTo(ActivationResult.ACTIVATED);

            verify(effects, times(2)).activate(any(), any(), any());
        }
    }

    @Nested
    class Scheduling {

        @Test
        void discardsTheUnscheduledTaskWhenSchedulingFails() {
            // Arrange
            when(scheduler.scheduleAsync(any(Duration.class), any(Runnable.class)))
                    .thenThrow(new RejectedExecutionException("scheduler stopped"));

            // Act
            Throwable failure = catchThrowable(() -> cleanup.cleanup(new PlayerLeftEvent(playerId)));
            cleanup.cancel(new PlayerJoinedEvent(playerId));

            // Assert
            assertThat(failure)
                    .as("scheduler rejection should be reported to the caller")
                    .isInstanceOf(RejectedExecutionException.class);

            assertThat(tasks)
                    .as("a failed schedule must not leave a cancellable task behind")
                    .isEmpty();

            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
        }
    }

    @Nested
    class Shutdown {

        @Test
        void cancelsTasksAndStopsDeliveries() {
            // Arrange
            events.post(new PlayerLeftEvent(playerId));

            // Act
            events.unregister(cleanup);
            cleanup.destroy();
            tasks.getFirst().command().run();
            events.post(new PlayerLeftEvent(UUID.randomUUID()));

            // Assert
            verify(tasks.getFirst().future()).cancel();
            assertThat(tasks)
                    .as("the destroyed subscriber should not schedule new tasks")
                    .hasSize(1);

            verify(cooldowns, never()).remove(any());
            verify(effects, never()).remove(any());
        }
    }

    /** Gives both real stores independently expiring state for the same player. */
    private void givenActiveState(UUID playerId, Duration cooldown, Duration effect) {
        cooldowns.trigger(playerId, AbilityType.SUPER_BREAKER, cooldown);
        effects.activate(playerId, AbilityType.SUPER_BREAKER, effect);
    }

    /** Leaves the player with a cleanup pending for the existing timed state. */
    private void givenOfflinePlayerWithActiveState(UUID playerId, Duration cooldown, Duration effect) {
        givenActiveState(playerId, cooldown, effect);
        events.post(new PlayerLeftEvent(playerId));
    }

    /** Runs captured callbacks even after cancellation to exercise stale-callback protection. */
    private void advanceAndRun(Duration elapsed) {
        clock.advance(elapsed);
        List.copyOf(tasks).stream().filter(task -> !task.deadline().isAfter(clock.instant()))
                .forEach(task -> task.command().run());
    }

    private record PlannedTask(Runnable command, Instant deadline, TaskHandle future) {}
}
