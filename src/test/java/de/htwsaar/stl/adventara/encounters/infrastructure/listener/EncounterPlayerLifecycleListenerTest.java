package de.htwsaar.stl.adventara.encounters.infrastructure.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.TestEncounterEntitySpawner;
import de.htwsaar.stl.adventara.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterCenter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterEnemy;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterSpawn;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterWave;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.registry.EncounterRegistry;
import de.htwsaar.stl.adventara.encounters.infrastructure.service.EncounterServiceImpl;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EncounterPlayerLifecycleListenerTest {
    private final EventBus events = new EventBus();
    private final EncounterRegistry registry = mock(EncounterRegistry.class);
    private final TestEncounterEntitySpawner spawner = new TestEncounterEntitySpawner();
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EncounterServiceImpl service =
            new EncounterServiceImpl(registry, spawner, scheduler, events);
    private final EncounterPlayerLifecycleListener listener =
            new EncounterPlayerLifecycleListener(events, service);
    private final UUID playerId = UUID.randomUUID();
    private final UUID otherPlayerId = UUID.randomUUID();
    private final EncounterSpawn spawn =
            new EncounterSpawn("world", new EncounterCenter(10, 20), 8);
    private final EncounterWave wave = new EncounterWave(0,
            List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
    private final Encounter rescue = new Encounter("rescue", spawn, List.of(wave), 180);
    private final Encounter otherRescue = new Encounter("other_rescue", spawn, List.of(wave), 180);
    private final Encounter delayedRescue = new Encounter("delayed_rescue", spawn,
            List.of(new EncounterWave(5, wave.enemies())), 180);

    @BeforeEach
    void setUp() {
        when(registry.getAll()).thenReturn(Map.of(
                rescue.id(), rescue, otherRescue.id(), otherRescue,
                delayedRescue.id(), delayedRescue));
        listener.register();
    }

    @Test
    void playerLeft_ShouldRemoveOnlyOwnedSessionsAndAllowAnotherAttempt() {
        // Arrange
        service.start(playerId, "farmer", rescue.id()).toCompletableFuture().join();
        service.start(otherPlayerId, "guard", otherRescue.id()).toCompletableFuture().join();
        var otherEntities = service.findSession(otherRescue.id()).orElseThrow().entityIds();
        // Act
        events.post(new PlayerLeftEvent(playerId));
        events.post(new PlayerLeftEvent(playerId));
        // Assert
        assertTrue(service.findSession(rescue.id()).isEmpty());
        assertEquals(otherEntities, spawner.spawnedEntities().keySet());
        assertEquals(EncounterStartResult.STARTED,
                service.start(playerId, "farmer", rescue.id()).toCompletableFuture().join());
    }

    @Test
    void playerLeft_ShouldCancelPendingWavesWithoutSpawning() {
        // Arrange
        var started = service.start(playerId, "farmer", delayedRescue.id()).toCompletableFuture();
        // Act
        events.post(new PlayerLeftEvent(playerId));
        scheduler.advanceTimeBy(Duration.ofSeconds(10));
        // Assert
        assertEquals(EncounterStartResult.ABORTED, started.join());
        assertTrue(service.findSessionsForPlayer(playerId).isEmpty());
        assertTrue(spawner.spawnedEntities().isEmpty());
    }

    @Test
    void unregister_ShouldDisconnectDepartureEvents() {
        // Arrange
        service.start(playerId, "farmer", rescue.id()).toCompletableFuture().join();
        listener.unregister();
        // Act
        events.post(new PlayerLeftEvent(playerId));
        // Assert
        assertFalse(service.findSession(rescue.id()).isEmpty());
        assertEquals(2, spawner.spawnedEntities().size());
    }

    @Test
    void shutdown_ShouldStopAllSessionsCancelDelaysAndRejectNewStarts() {
        // Arrange
        service.start(playerId, "farmer", rescue.id()).toCompletableFuture().join();
        var pending = service.start(otherPlayerId, "guard", delayedRescue.id())
                .toCompletableFuture();
        // Act
        service.shutdown();
        service.shutdown();
        scheduler.advanceTimeBy(Duration.ofSeconds(10));
        // Assert
        assertTrue(service.findSessionsForPlayer(playerId).isEmpty());
        assertTrue(service.findSessionsForPlayer(otherPlayerId).isEmpty());
        assertTrue(spawner.spawnedEntities().isEmpty());
        assertEquals(EncounterStartResult.ABORTED, pending.join());
        assertEquals(EncounterStartResult.ABORTED,
                service.start(playerId, "farmer", rescue.id()).toCompletableFuture().join());
    }
}
