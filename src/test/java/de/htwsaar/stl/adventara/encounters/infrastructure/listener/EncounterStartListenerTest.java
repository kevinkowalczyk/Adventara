package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterEntitySpawner;
import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterService;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterServiceImpl;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterCenter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterEnemy;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterSpawn;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterWave;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.registry.EncounterRegistry;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.EncounterTestSupport;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class EncounterStartListenerTest {
    private final EventBus events = new EventBus();
    private final EncounterService encounters = mock(EncounterService.class);
    private final EncounterStartFeedback feedback = mock(EncounterStartFeedback.class);
    private final EncounterStartListener listener =
            new EncounterStartListener(mock(DomainEventSubscriptions.class), encounters, feedback);
    private final EncounterStartRequestedEvent request = new EncounterStartRequestedEvent(
            UUID.randomUUID(), "farmer", "rescue");
    private final EncounterRegistry registry = mock(EncounterRegistry.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final EventBus actualEvents = new EventBus();
    private final EncounterServiceImpl actualService = new EncounterServiceImpl(
            registry, spawner, new TestPlatformTaskScheduler(),
            new GreenrobotDomainEventPublisher(actualEvents), EncounterTestSupport.loadedPlayers(),
            event -> CompletableFuture.completedStage(null));
    private final EncounterStartListener actualListener = new EncounterStartListener(mock(DomainEventSubscriptions.class),
            actualService, feedback);

    @BeforeEach
    void setUp() {
        events.register(listener);
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
        actualEvents.unregister(actualListener);
    }

    @ParameterizedTest
    @EnumSource(EncounterStartResult.class)
    void request_ShouldStartReferencedEncounterAndReportEachOutcome(EncounterStartResult result) {
        // Arrange
        when(encounters.start(request.player(), request.npcId(), request.encounterId()))
                .thenReturn(CompletableFuture.completedStage(result));
        // Act
        events.post(request);
        // Assert
        verify(encounters).start(request.player(), request.npcId(), request.encounterId());
        verify(feedback).send(request.player(), result);
    }

    @Test
    void request_ShouldReturnWithoutBlockingAndWaitForCompletedStart() {
        // Arrange
        CompletableFuture<EncounterStartResult> pendingStart = new CompletableFuture<>();
        when(encounters.start(any(), any(), any())).thenReturn(pendingStart);
        // Act
        events.post(request);
        // Assert
        assertFalse(pendingStart.isDone());
        verifyNoInteractions(feedback);
        pendingStart.complete(EncounterStartResult.STARTED);
        verify(feedback).send(request.player(), EncounterStartResult.STARTED);
    }

    @Test
    void request_ShouldReportAsynchronousFailure() {
        // Arrange
        when(encounters.start(any(), any(), any())).thenReturn(
                CompletableFuture.failedStage(new IllegalStateException("cleanup failed")));
        // Act
        events.post(request);
        // Assert
        verify(feedback).send(request.player(), EncounterStartResult.FAILED);
    }

    @Test
    void request_ShouldReportSynchronousFailure() {
        // Arrange
        when(encounters.start(any(), any(), any()))
                .thenThrow(new IllegalStateException("shutdown"));
        // Act
        events.post(request);
        // Assert
        verify(feedback).send(request.player(), EncounterStartResult.FAILED);
    }

    @Test
    void registrationHandle_ShouldDisconnectDialogueRequests() {
        // Arrange
        events.unregister(listener);
        // Act
        events.post(request);
        // Assert
        verifyNoInteractions(encounters, feedback);
    }

    @Test
    void repeatedRequests_ShouldReserveOnceAndReportBusyToOtherPlayer() {
        // Arrange
        EncounterSpawn spawn = new EncounterSpawn("world", new EncounterCenter(10, 20), 8);
        Encounter definition = new Encounter("rescue", spawn, List.of(new EncounterWave(0,
                List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
        when(registry.getAll()).thenReturn(Map.of(definition.id(), definition));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), eq(spawn), eq(EnemyKey.minecraft("zombie")))).thenReturn(pendingSpawn);
        actualEvents.register(actualListener);
        UUID otherPlayer = UUID.randomUUID();
        // Act
        actualEvents.post(request);
        actualEvents.post(new EncounterStartRequestedEvent(otherPlayer, "farmer", "rescue"));
        // Assert
        verify(feedback).send(otherPlayer, EncounterStartResult.ALREADY_RUNNING);
        verify(spawner).spawn(any(), eq(spawn), eq(EnemyKey.minecraft("zombie")));
        assertEquals(request.player(),
                actualService.findSession("rescue").orElseThrow().playerId());
        pendingSpawn.complete(UUID.randomUUID());
        verify(feedback).send(request.player(), EncounterStartResult.STARTED);
    }
}
