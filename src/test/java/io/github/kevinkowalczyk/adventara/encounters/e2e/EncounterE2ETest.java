package io.github.kevinkowalczyk.adventara.encounters.e2e;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.EncounterTestFixture;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.greenrobot.eventbus.EventBus;
import org.jooq.DSLContext;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.SubscriberExceptionEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.api.io.TempDir;

/**
 * Core E2E journeys through the production event listeners, YAML loading and SQLite persistence.
 * The whole stack is wired by {@link EncounterTestFixture}; only the entity boundary is controlled.
 */
public class EncounterE2ETest {

    private static final EncounterId ENCOUNTER = EncounterId.of("rescue");
    private static final String RESCUE_YAML = """
            id: rescue
            spawn:
              world: world
              center:
                x: 10
                z: 20
              radius: 8
            waves:
              - delay-seconds: 2
                enemies:
                  - target: minecraft:zombie
                    amount: 2
              - delay-seconds: 3
                enemies:
                  - target: minecraft:skeleton
                    amount: 1
            timeout-seconds: 5
            """;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();
    private final DSLContext dsl = database.dsl();

    @TempDir
    Path dataFolder;

    private final UUID player = UUID.randomUUID();
    private final ControlledSpawner spawner = new ControlledSpawner();
    private final SubscriberFailures subscriberFailures = new SubscriberFailures();
    private final List<EncounterFinishedEvent> finished = new ArrayList<>();
    private final List<EncounterStatusUpdatedEvent> statusChanges = new ArrayList<>();

    private EncounterTestFixture fixture;
    private EncounterSessionService encounters;
    private EncounterCache cache;
    private EncounterDao dao;
    private PlayerLoadCoordinator loads;
    private PlayerDataCache dirty;
    private TestPlatformTaskScheduler scheduler;
    private TestEncounterStartFeedback feedback;
    private EventBus events;

    @BeforeEach
    void wireStackAndRegisterDefinitions() throws Exception {
        Files.createDirectories(dataFolder.resolve("encounters"));
        Files.writeString(dataFolder.resolve("encounters/rescue.yml"), RESCUE_YAML);
        EncounterRegistry registry = EncounterTestFixture.registry(
                new EncounterLoaderYamlImpl(new EncounterParserYamlImpl(), dataFolder),
                List.of("rescue.yml"));
        fixture = EncounterTestFixture.create(database, registry, spawner);
        encounters = fixture.sessions;
        cache = fixture.player.encounterCache;
        dao = fixture.player.daos.encounters;
        loads = fixture.player.coordinator;
        dirty = fixture.player.playerData;
        scheduler = fixture.scheduler;
        feedback = fixture.feedback;
        events = fixture.eventBus;

        fixture.registrar.registerDefinitions();
        events.register(this);
        events.register(subscriberFailures);
    }

    @AfterEach
    void releaseTestResources() {
        events.unregister(this);
        events.unregister(subscriberFailures);
        assertThat(subscriberFailures.failures).isEmpty();
    }

    @Nested
    class DelayedStart {

        @Test
        void exclusiveOwnershipAndTimeoutFailOnlyTheOwnerAndCancelWork() {
            // Arrange
            UUID contender = UUID.randomUUID();
            PlayerLogins.login(fixture.logins, player);
            PlayerLogins.login(fixture.logins, contender);
            assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isEqualTo(1);
            assertThat(dirty.isDirty(player)).isFalse();

            // Act: the owner requests the YAML-defined encounter.
            events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));

            // Assert: the configured delay and asynchronous spawning gate start feedback.
            EncounterSession reserved = encounters.findSession(ENCOUNTER).orElseThrow();
            assertThat(reserved.playerId()).isEqualTo(player);
            assertThat(feedback.messages()).isEmpty();
            scheduler.advanceTimeBy(Duration.ofSeconds(2).minusNanos(1));
            assertThat(spawner.requests).isEmpty();
            scheduler.advanceTimeBy(Duration.ofNanos(1));
            assertThat(spawner.requests).hasSize(1);
            assertThat(encounters.findSession(ENCOUNTER).orElseThrow().state())
                    .isEqualTo(EncounterSessionState.STARTING);
            assertThat(feedback.messages()).isEmpty();
            spawner.completeSpawns();
            assertThat(spawner.requests).hasSize(2).allSatisfy(request -> {
                assertThat(request.session.id()).isEqualTo(reserved.id());
                assertThat(request.session.playerId()).isEqualTo(player);
                assertThat(request.session.npcId()).isEqualTo(NpcId.of("farmer"));
                assertThat(request.target).isEqualTo(EnemyKey.minecraft("zombie"));
                assertThat(request.spawn).isEqualTo(new EncounterSpawn("world",
                        new EncounterCenter(10, 20), 8));
            });
            assertThat(feedback.messages()).containsExactly(
                    new TestEncounterStartFeedback.Message(player, EncounterStartResult.STARTED));
            EncounterSession running = encounters.findSession(ENCOUNTER).orElseThrow();
            assertThat(running.state()).isEqualTo(EncounterSessionState.RUNNING);
            assertThat(running.entityIds())
                    .containsExactlyInAnyOrderElementsOf(spawner.entities.keySet());
            running.entityIds().forEach(entity -> assertThat(encounters.findSessionByEntity(entity))
                    .contains(running));

            // Act: another loaded player requests the reserved encounter.
            events.post(new EncounterStartRequestedEvent(contender, NpcId.of("other-farmer"), ENCOUNTER));

            // Assert
            assertThat(feedback.messages()).containsExactly(
                    new TestEncounterStartFeedback.Message(player, EncounterStartResult.STARTED),
                    new TestEncounterStartFeedback.Message(
                            contender, EncounterStartResult.ALREADY_RUNNING));
            assertThat(encounters.findSession(ENCOUNTER)).contains(running);
            assertThat(cache.get(contender, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
            assertThat(dirty.isDirty(contender)).isFalse();

            // Act & Assert: only the owner fails, exactly at the running-session timeout.
            scheduler.advanceTimeBy(Duration.ofSeconds(5).minusNanos(1));
            assertThat(finished).isEmpty();
            assertThat(statusChanges).isEmpty();
            assertThat(encounters.findSession(ENCOUNTER)).contains(running);
            scheduler.advanceTimeBy(Duration.ofNanos(1));
            assertThat(finished).containsExactly(new EncounterFinishedEvent(running.id(), player,
                    ENCOUNTER, loads.currentSession(player).orElseThrow().generation(),
                    EncounterOutcome.FAILED));
            assertThat(statusChanges).containsExactly(new EncounterStatusUpdatedEvent(player,
                    ENCOUNTER, EncounterStatus.INCOMPLETE, EncounterStatus.FAILED));
            assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
            assertThat(dirty.isDirty(player)).isTrue();
            assertThat(cache.get(contender, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
            assertThat(dirty.isDirty(contender)).isFalse();
            assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
            assertThat(spawner.entities).isEmpty();
            running.entityIds().forEach(entity ->
                    assertThat(encounters.findSessionByEntity(entity)).isEmpty());
            scheduler.advanceTimeBy(Duration.ofMinutes(1));
            assertThat(spawner.requests).hasSize(2);
            assertThat(finished).hasSize(1);
            assertThat(statusChanges).hasSize(1);
        }
    }

    @Nested
    class LeaveDuringPendingCleanup {

        @Test
        void persistsFailureBeforeRejoinAndReleasesTheOldReservation() {
            // Arrange: a running attempt whose external entity cleanup will remain pending.
            PlayerLogins.login(fixture.logins, player);
            long oldGeneration = loads.currentSession(player).orElseThrow().generation();
            events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));
            scheduler.advanceTimeBy(Duration.ofSeconds(2));
            spawner.completeSpawns();
            EncounterSession old = encounters.findSession(ENCOUNTER).orElseThrow();
            spawner.deferRemovals = true;

            // Act: the production leave listener saves the departing login.
            events.post(new PlayerLeftEvent(player));

            // Assert: SQL and cache unload complete before external cleanup.
            assertThat(spawner.removals).hasSize(2)
                    .allSatisfy(removal -> assertThat(removal).isNotDone());
            assertThat(encounters.findSession(ENCOUNTER).orElseThrow().state())
                    .isEqualTo(EncounterSessionState.STOPPING);
            assertThat(spawner.entities).hasSize(2);
            assertThat(dao.readPlayerEncounters(player).statuses()).containsExactlyEntriesOf(
                    Map.of(ENCOUNTER, EncounterStatus.FAILED));
            assertThat(cache.getAll(player).statuses()).isEmpty();
            assertThat(loads.currentSession(player)).isEmpty();
            assertThat(dirty.isDirty(player)).isFalse();
            assertThat(finished).containsExactly(new EncounterFinishedEvent(old.id(), player,
                    ENCOUNTER, oldGeneration, EncounterOutcome.FAILED));

            // Act: the player rejoins before old cleanup completes.
            PlayerLogins.login(fixture.logins, player);

            // Assert: the new login restores the failure and old cleanup releases its reservation.
            assertThat(loads.currentSession(player).orElseThrow().generation())
                    .isGreaterThan(oldGeneration);
            assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
            assertThat(dirty.isDirty(player)).isFalse();
            assertThat(encounters.findSession(ENCOUNTER).orElseThrow().id()).isEqualTo(old.id());
            spawner.completeRemovals();
            assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
            assertThat(spawner.entities).isEmpty();
            old.entityIds().forEach(entity ->
                    assertThat(encounters.findSessionByEntity(entity)).isEmpty());

            // Act: start a new attempt late enough that the old timeout would precede its timeout.
            scheduler.advanceTimeBy(Duration.ofSeconds(1));
            events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));
            scheduler.advanceTimeBy(Duration.ofSeconds(2));
            spawner.completeSpawns();
            EncounterSession replacement = encounters.findSession(ENCOUNTER).orElseThrow();

            // Assert
            assertThat(replacement.id()).isNotEqualTo(old.id());
            assertThat(replacement.state()).isEqualTo(EncounterSessionState.RUNNING);
            scheduler.advanceTimeBy(Duration.ofSeconds(2));
            assertThat(encounters.findSession(ENCOUNTER)).contains(replacement);
            assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
            assertThat(dirty.isDirty(player)).isFalse();
            assertThat(finished).hasSize(1);
            assertThat(statusChanges).containsExactly(new EncounterStatusUpdatedEvent(player,
                    ENCOUNTER, EncounterStatus.INCOMPLETE, EncounterStatus.FAILED));
            spawner.deferRemovals = false;
            events.post(new PlayerLeftEvent(player));
            assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
        }
    }

    @Subscribe
    public void onFinished(EncounterFinishedEvent event) {
        finished.add(event);
    }

    @Subscribe
    public void onStatusUpdated(EncounterStatusUpdatedEvent event) {
        statusChanges.add(event);
    }

    /** Controls only the external entity boundary; production code owns every lifecycle callback. */
    static class ControlledSpawner implements EncounterEntitySpawner {
        final List<SpawnRequest> requests = new ArrayList<>();
        final Map<UUID, EncounterSession> entities = new LinkedHashMap<>();
        final List<CompletableFuture<Void>> removals = new ArrayList<>();
        boolean deferRemovals;

        @Override
        public CompletionStage<UUID> spawn(
                EncounterSession session,
                EncounterSpawn spawn,
                EnemyKey target
        ) {
            CompletableFuture<UUID> completion = new CompletableFuture<>();
            requests.add(new SpawnRequest(session, spawn, target, completion));
            return completion;
        }

        void completeSpawns() {
            while (true) {
                var pending = requests.stream().filter(request -> !request.completion.isDone())
                        .findFirst();
                if (pending.isEmpty()) {
                    return;
                }
                SpawnRequest request = pending.orElseThrow();
                UUID entity = UUID.randomUUID();
                entities.put(entity, request.session);
                request.completion.complete(entity);
            }
        }

        @Override
        public CompletionStage<Void> remove(UUID entity) {
            CompletableFuture<Void> completion = new CompletableFuture<>();
            CompletionStage<Void> removed = completion.thenRun(() -> entities.remove(entity));
            removals.add(completion);
            if (!deferRemovals) {
                completion.complete(null);
            }
            return removed;
        }

        void completeRemovals() {
            removals.forEach(removal -> removal.complete(null));
        }

        record SpawnRequest(EncounterSession session, EncounterSpawn spawn,
                            EnemyKey target, CompletableFuture<UUID> completion) {}
    }

    static class SubscriberFailures {
        final List<Throwable> failures = new ArrayList<>();

        @Subscribe
        public void onSubscriberException(SubscriberExceptionEvent event) {
            failures.add(event.throwable);
        }
    }
}
