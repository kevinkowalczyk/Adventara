package io.github.kevinkowalczyk.adventara.encounters.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

public class EncounterOutcomeServiceTest {
    private final UUID player = UUID.randomUUID();
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final EncounterCache cache = spy(new EncounterCache(dirty));
    private final EventBus events = new EventBus();
    private final Queue<EncounterStatusUpdatedEvent> updates = new ConcurrentLinkedQueue<>();
    private final EncounterOutcomeService lifecycle =
            new EncounterOutcomeService(cache, new GreenrobotDomainEventPublisher(events));

    @BeforeEach
    void setUp() {
        events.register(this);
    }

    @Test
    void failedAttempt_ShouldAllowLaterCompletionAndPreserveThatOutcome() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
        // Act
        boolean failed = lifecycle.failEncounter(player, "rescue");
        var failedSnapshot = cache.getAll(player).statuses();
        boolean repeatedFailure = lifecycle.failEncounter(player, "rescue");
        boolean completed = lifecycle.completeEncounter(player, "rescue");
        boolean laterFailure = lifecycle.failEncounter(player, "rescue");
        boolean repeatedCompletion = lifecycle.completeEncounter(player, "rescue");
        // Assert
        assertThat(failed).isTrue();
        assertThat(failedSnapshot).containsEntry("rescue", EncounterStatus.FAILED);
        assertThat(repeatedFailure).isFalse();
        assertThat(completed).isTrue();
        assertThat(laterFailure).isFalse();
        assertThat(repeatedCompletion).isFalse();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.COMPLETED);
        assertThat(dirty.getDirtyVersion(player)).isEqualTo(2);
    }

    @Test
    void unknownEncounter_ShouldNotInventAnOutcome() {
        // Arrange
        // Act
        boolean failed = lifecycle.failEncounter(player, "missing");
        boolean completed = lifecycle.completeEncounter(player, "missing");
        // Assert
        assertThat(failed).isFalse();
        assertThat(completed).isFalse();
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(dirty.getDirtyPlayers()).isEmpty();
    }

    static Stream<Arguments> transitions() {
        return Stream.of(EncounterStatus.values()).flatMap(previous ->
                Stream.of(EncounterStatus.FAILED, EncounterStatus.COMPLETED)
                        .map(next -> Arguments.of(previous, next,
                                previous == EncounterStatus.INCOMPLETE
                                        || previous == EncounterStatus.FAILED
                                        && next == EncounterStatus.COMPLETED)));
    }

    @ParameterizedTest
    @MethodSource("transitions")
    void resultAction_ShouldEnforceTransitionRules(
            EncounterStatus previous, EncounterStatus next, boolean allowed) {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(player, Map.of("rescue", previous)));
        // Act
        boolean changed = next == EncounterStatus.COMPLETED
                ? lifecycle.completeEncounter(player, "rescue")
                : lifecycle.failEncounter(player, "rescue");
        // Assert
        assertThat(changed).isEqualTo(allowed);
        assertThat(cache.get(player, "rescue")).contains(allowed ? next : previous);
        assertThat(dirty.isDirty(player)).isEqualTo(allowed);
        if (allowed) {
            assertThat(updates).containsExactly(
                    new EncounterStatusUpdatedEvent(player, "rescue", previous, next));
        } else {
            assertThat(updates).isEmpty();
        }
    }

    @Test
    void competingSuccessAndFailure_ShouldCommitOnlyAllowedTransitions() throws Exception {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
        // Act
        ConcurrentTestActions.runConcurrently(
                () -> lifecycle.completeEncounter(player, "rescue"),
                () -> lifecycle.failEncounter(player, "rescue"));
        // Assert
        assertThat(cache.get(player, "rescue"))
                .hasValueSatisfying(status -> assertThat(status)
                        .isIn(EncounterStatus.FAILED, EncounterStatus.COMPLETED));
        assertThat(updates.size()).isBetween(1, 2);
        assertThat(updates).allSatisfy(event ->
                assertThat(event.previousStatus().canTransitionTo(event.status())).isTrue());
        assertThat(dirty.getDirtyVersion(player)).isEqualTo(updates.size());
    }

    @Test
    void competingFailureBetweenReadAndCommit_ShouldRejectWithoutRetrying() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
        doAnswer(invocation -> {
            cache.put(player, "rescue", EncounterStatus.FAILED);
            return false;
        }).when(cache).compareAndSet(player, "rescue",
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
        // Act
        boolean completed = lifecycle.completeEncounter(player, "rescue");
        // Assert
        assertThat(completed).isFalse();
        verify(cache, times(1)).get(player, "rescue");
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.FAILED);
        assertThat(updates).isEmpty();
        verify(cache, times(1)).compareAndSet(player, "rescue",
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
    }

    @Test
    void removalBetweenReadAndCommit_ShouldNotRecreatePlayer() {
        // Arrange
        cache.putAll(new PlayerEncounterStatuses(player, Map.of("rescue", EncounterStatus.INCOMPLETE)));
        doAnswer(invocation -> {
            cache.remove(player).statuses();
            return false;
        }).when(cache).compareAndSet(player, "rescue",
                EncounterStatus.INCOMPLETE, EncounterStatus.COMPLETED);
        // Act
        boolean completed = lifecycle.completeEncounter(player, "rescue");
        // Assert
        assertThat(completed).isFalse();
        assertThat(cache.getAllCached()).isEmpty();
        assertThat(updates).isEmpty();
        assertThat(dirty.getDirtyPlayers()).isEmpty();
    }

    @Subscribe
    public void onStatusUpdated(EncounterStatusUpdatedEvent event) {
        updates.add(event);
    }
}
