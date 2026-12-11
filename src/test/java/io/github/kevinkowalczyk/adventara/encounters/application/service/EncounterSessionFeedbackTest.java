package io.github.kevinkowalczyk.adventara.encounters.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Start feedback and interruption rules of the session service. */
class EncounterSessionFeedbackTest {
    private static final UUID PLAYER = UUID.randomUUID();

    private final EncounterDefinitionSource registry = mock(EncounterDefinitionSource.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final EncounterStartFeedback feedback = mock(EncounterStartFeedback.class);
    private final EncounterSessionService service = spy(new EncounterSessionService(
            registry, spawner, new TestPlatformTaskScheduler(),
            new GreenrobotDomainEventPublisher(new EventBus()), EncounterTestSupport.loadedPlayers(),
            event -> CompletableFuture.completedStage(null), feedback));

    private Encounter givenRunnableEncounter() {
        EncounterSpawn spawn = new EncounterSpawn("world", new EncounterCenter(10, 20), 8);
        Encounter encounter = new Encounter(EncounterId.of("rescue"), spawn, List.of(new EncounterWave(0,
                List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
        when(registry.getAll()).thenReturn(Map.of(encounter.id(), encounter));
        return encounter;
    }

    @ParameterizedTest
    @EnumSource(EncounterStartResult.class)
    void requestStart_ShouldReportEachStartResult(EncounterStartResult result) {
        doReturn(CompletableFuture.completedStage(result)).when(service).start(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        verify(feedback).send(PLAYER, result);
    }

    @Test
    void requestStart_ShouldWaitForTheStartBeforeReporting() {
        CompletableFuture<EncounterStartResult> pending = new CompletableFuture<>();
        doReturn(pending).when(service).start(any(), any(), any());

        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        verifyNoInteractions(feedback);
        pending.complete(EncounterStartResult.STARTED);
        verify(feedback).send(PLAYER, EncounterStartResult.STARTED);
    }

    @Test
    void requestStart_ShouldReportAsynchronousFailureAsFailed() {
        doReturn(CompletableFuture.failedStage(new IllegalStateException("cleanup failed")))
                .when(service).start(any(), any(), any());

        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        verify(feedback).send(PLAYER, EncounterStartResult.FAILED);
    }

    @Test
    void requestStart_ShouldReportSynchronousFailureAsFailed() {
        doThrow(new IllegalStateException("shutdown")).when(service).start(any(), any(), any());

        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        verify(feedback).send(PLAYER, EncounterStartResult.FAILED);
    }

    @Test
    void requestStart_ShouldReserveOnceAndReportBusyToAnotherPlayer() {
        Encounter encounter = givenRunnableEncounter();
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), eq(encounter.spawn()), eq(EnemyKey.minecraft("zombie"))))
                .thenReturn(pendingSpawn);
        UUID otherPlayer = UUID.randomUUID();

        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));
        service.requestStart(otherPlayer, NpcId.of("farmer"), EncounterId.of("rescue"));

        verify(feedback).send(otherPlayer, EncounterStartResult.ALREADY_RUNNING);
        assertThat(service.findSession(EncounterId.of("rescue")).orElseThrow().playerId()).isEqualTo(PLAYER);
        pendingSpawn.complete(UUID.randomUUID());
        verify(feedback).send(PLAYER, EncounterStartResult.STARTED);
    }

    @Test
    void enemyRemoved_ShouldStopTheSessionAndReportAbortedAfterCleanup() {
        givenRunnableEncounter();
        UUID entity = UUID.randomUUID();
        when(spawner.spawn(any(), any(), any())).thenReturn(CompletableFuture.completedStage(entity));
        when(spawner.remove(entity)).thenReturn(CompletableFuture.completedStage(null));
        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        service.enemyRemoved(entity, "DESPAWN");

        verify(spawner).remove(entity);
        verify(feedback).send(PLAYER, EncounterStartResult.ABORTED);
    }

    @Test
    void enemyRemoved_ShouldStillReportAbortedWhenCleanupFails() {
        givenRunnableEncounter();
        UUID entity = UUID.randomUUID();
        when(spawner.spawn(any(), any(), any())).thenReturn(CompletableFuture.completedStage(entity));
        when(spawner.remove(entity)).thenReturn(
                CompletableFuture.failedStage(new IllegalStateException("cannot remove")));
        service.requestStart(PLAYER, NpcId.of("farmer"), EncounterId.of("rescue"));

        service.enemyRemoved(entity, "UNLOAD");

        verify(feedback).send(PLAYER, EncounterStartResult.ABORTED);
    }

    @Test
    void enemyRemoved_ShouldIgnoreUntrackedEntities() {
        service.enemyRemoved(UUID.randomUUID(), "DESPAWN");

        verify(feedback, never()).send(any(), any());
        verify(spawner, never()).remove(any());
    }
}
