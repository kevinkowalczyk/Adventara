package io.github.kevinkowalczyk.adventara.encounters.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterOutcomePublisher;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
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
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Behaviour of {@link EncounterSessionService} built with its plain constructor. The Spring wiring
 * checks that used to live here are covered by the application wiring smoke test.
 */
public class EncounterSessionServiceContextTest {
    private final EncounterDefinitionSource registry = mock(EncounterDefinitionSource.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final PlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EventBus events = new EventBus();
    private final TestEncounterEntitySpawner fakeSpawner = new TestEncounterEntitySpawner();
    private final List<EncounterSessionLifecycleEvent> lifecycle = new ArrayList<>();
    private final Encounter rescue = new Encounter(EncounterId.of("rescue"),
            new EncounterSpawn("world", new EncounterCenter(10, 20), 8),
            List.of(new EncounterWave(0,
                    List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);

    private EncounterSessionService service(EncounterEntitySpawner entitySpawner) {
        return new EncounterSessionService(
                registry,
                entitySpawner,
                scheduler,
                new GreenrobotDomainEventPublisher(events),
                EncounterTestSupport.loadedPlayers(),
                (EncounterOutcomePublisher) event -> CompletableFuture.completedStage(null),
                mock(EncounterStartFeedback.class));
    }

    @Nested
    class Start {

        @Test
        void returnsUnknownEncounterForAnIdWithoutDefinition() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of());
            EncounterSessionService service = service(spawner);

            // Act
            EncounterStartResult result = service.start(UUID.randomUUID(), NpcId.of("farmer"),
                    EncounterId.of("unknown")).toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.UNKNOWN_ENCOUNTER, result);
        }
    }

    @Nested
    class Lifecycle {

        @Test
        void notifiesObserversForDirectStartWithoutDialogueRequest() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(rescue.id(), rescue));
            events.register(EncounterSessionServiceContextTest.this);
            EncounterSessionService service = service(fakeSpawner);

            try {
                // Act
                EncounterStartResult result = service.start(UUID.randomUUID(), NpcId.of("farmer"),
                        EncounterId.of("rescue")).toCompletableFuture().join();
                UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
                boolean stopped = service.stop(sessionId).toCompletableFuture().join();

                // Assert
                assertEquals(EncounterStartResult.STARTED, result);
                assertTrue(stopped);
                assertEquals(List.of(EncounterSessionLifecycleEvent.Type.RESERVED,
                                EncounterSessionLifecycleEvent.Type.RELEASED),
                        lifecycle.stream().map(EncounterSessionLifecycleEvent::type).toList());
                assertTrue(lifecycle.stream().allMatch(event -> event.session().id().equals(sessionId)));
                assertTrue(fakeSpawner.spawnedEntities().isEmpty());
            } finally {
                events.unregister(EncounterSessionServiceContextTest.this);
            }
        }
    }

    @Nested
    class Shutdown {

        @Test
        void stopsLiveSessionsAndRemovesTheirEntities() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(rescue.id(), rescue));
            EncounterSessionService service = service(fakeSpawner);
            UUID playerId = UUID.randomUUID();
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Act
            service.shutdownSessions().toCompletableFuture().join();

            // Assert
            assertTrue(service.findSessionsForPlayer(playerId).isEmpty());
            assertTrue(fakeSpawner.spawnedEntities().isEmpty());
        }
    }

    @Subscribe
    public void onLifecycle(EncounterSessionLifecycleEvent event) {
        lifecycle.add(event);
    }
}
