package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterOutcomePublisher;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.UnsatisfiedDependencyException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class EncounterSessionServiceContextTest {
    private final EncounterDefinitionSource registry = mock(EncounterDefinitionSource.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final PlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EventBus events = new EventBus();
    private final TestEncounterEntitySpawner integrationSpawner = new TestEncounterEntitySpawner();
    private final List<EncounterSessionLifecycleEvent> lifecycle = new ArrayList<>();

    @Test
    void startup_ShouldRejectMissingPlatformAdapter() {
        // Arrange
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterSessionService.class);
            context.registerBean(EventBus.class, () -> events);
            registerDomainEventPorts(context);
            context.registerBean(PlayerLoadCoordinator.class, EncounterTestSupport::loadedPlayers);
            context.registerBean(EncounterOutcomePublisher.class,
                    () -> event -> CompletableFuture.completedStage(null));
            context.registerBean(EncounterStartFeedback.class, () -> mock(EncounterStartFeedback.class));
            context.registerBean(EncounterDefinitionSource.class, () -> registry);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            // Act
            UnsatisfiedDependencyException error = assertThrows(
                    UnsatisfiedDependencyException.class, context::refresh);
            // Assert
            assertTrue(error.getMessage().contains("EncounterEntitySpawner"));
        }
    }

    @Test
    void service_ShouldBeInjectableOncePlatformDependenciesAreAvailable() {
        // Arrange
        when(registry.getAll()).thenReturn(Map.of());
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterSessionService.class);
            context.registerBean(EventBus.class, () -> events);
            registerDomainEventPorts(context);
            context.registerBean(PlayerLoadCoordinator.class, EncounterTestSupport::loadedPlayers);
            context.registerBean(EncounterOutcomePublisher.class,
                    () -> event -> CompletableFuture.completedStage(null));
            context.registerBean(EncounterStartFeedback.class, () -> mock(EncounterStartFeedback.class));
            context.registerBean(EncounterDefinitionSource.class, () -> registry);
            context.registerBean(EncounterEntitySpawner.class, () -> spawner);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            context.refresh();
            // Act
            EncounterSessionService service = context.getBean(EncounterSessionService.class);
            EncounterStartResult result = service.start(UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("unknown"))
                    .toCompletableFuture().join();
            // Assert
            assertEquals(EncounterStartResult.UNKNOWN_ENCOUNTER, result);
        }
    }

    @Test
    void service_ShouldNotifyLifecycleObserversForDirectStartWithoutDialogueRequest() {
        // Arrange
        Encounter encounter = new Encounter(EncounterId.of("rescue"),
                new EncounterSpawn("world", new EncounterCenter(10, 20), 8),
                List.of(new EncounterWave(0,
                        List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
        when(registry.getAll()).thenReturn(Map.of(encounter.id(), encounter));
        events.register(this);
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterSessionService.class);
            context.registerBean(EventBus.class, () -> events);
            registerDomainEventPorts(context);
            context.registerBean(PlayerLoadCoordinator.class, EncounterTestSupport::loadedPlayers);
            context.registerBean(EncounterOutcomePublisher.class,
                    () -> event -> CompletableFuture.completedStage(null));
            context.registerBean(EncounterStartFeedback.class, () -> mock(EncounterStartFeedback.class));
            context.registerBean(EncounterDefinitionSource.class, () -> registry);
            context.registerBean(EncounterEntitySpawner.class, () -> integrationSpawner);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            context.refresh();
            EncounterSessionService service = context.getBean(EncounterSessionService.class);
            // Act
            EncounterStartResult result = service.start(UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            boolean stopped = service.stop(sessionId).toCompletableFuture().join();
            // Assert
            assertEquals(EncounterStartResult.STARTED, result);
            assertTrue(stopped);
            assertEquals(List.of(EncounterSessionLifecycleEvent.Type.RESERVED,
                            EncounterSessionLifecycleEvent.Type.RELEASED),
                    lifecycle.stream().map(EncounterSessionLifecycleEvent::type).toList());
            assertTrue(lifecycle.stream().allMatch(event -> event.session().id().equals(sessionId)));
            assertTrue(integrationSpawner.spawnedEntities().isEmpty());
        } finally {
            events.unregister(this);
        }
    }

    @Test
    void closingContext_ShouldStopLiveSessionsThroughPreDestroy() {
        // Arrange
        Encounter encounter = new Encounter(EncounterId.of("rescue"),
                new EncounterSpawn("world", new EncounterCenter(10, 20), 8),
                List.of(new EncounterWave(0,
                        List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
        when(registry.getAll()).thenReturn(Map.of(encounter.id(), encounter));
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(EncounterSessionService.class);
            context.registerBean(EventBus.class, () -> events);
            registerDomainEventPorts(context);
            context.registerBean(PlayerLoadCoordinator.class, EncounterTestSupport::loadedPlayers);
            context.registerBean(EncounterOutcomePublisher.class,
                    () -> event -> CompletableFuture.completedStage(null));
            context.registerBean(EncounterStartFeedback.class, () -> mock(EncounterStartFeedback.class));
            context.registerBean(EncounterDefinitionSource.class, () -> registry);
            context.registerBean(EncounterEntitySpawner.class, () -> integrationSpawner);
            context.registerBean(PlatformTaskScheduler.class, () -> scheduler);
            context.refresh();
            EncounterSessionService service = context.getBean(EncounterSessionService.class);
            UUID playerId = UUID.randomUUID();
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            // Act
            context.close();
            // Assert
            assertTrue(service.findSessionsForPlayer(playerId).isEmpty());
            assertTrue(integrationSpawner.spawnedEntities().isEmpty());
        }
    }

    private void registerDomainEventPorts(AnnotationConfigApplicationContext context) {
        context.registerBean(DomainEventPublisher.class,
                () -> new GreenrobotDomainEventPublisher(events));
        context.registerBean(DomainEventSubscriptions.class,
                () -> new GreenrobotDomainEventSubscriptions(events));
    }

    @Subscribe
    public void onLifecycle(EncounterSessionLifecycleEvent event) {
        lifecycle.add(event);
    }

}
