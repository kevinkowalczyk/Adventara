package io.github.kevinkowalczyk.adventara.encounters.infrastructure.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

import io.github.kevinkowalczyk.adventara.encounters.EncounterTestFixture;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoader;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.Subscribe;
import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Encounter outcomes through sessions, the event bus, the player-data lifecycle and SQLite, without Spring. */
public class EncounterOutcomesIntegrationTest {

    private static final EncounterId RESCUE = EncounterId.of("rescue");
    private static final String RESCUE_YAML = """
            id: rescue
            spawn:
              world: world
              center:
                x: 10
                z: 20
              radius: 8
            waves:
              - enemies:
                  - target: minecraft:zombie
                    amount: 1
            timeout-seconds: 180
            """;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DSLContext dsl = database.dsl();
    private final UUID player = UUID.randomUUID();
    private final TestEncounterEntitySpawner spawner = spy(new TestEncounterEntitySpawner());
    private final EncounterTestFixture fixture = EncounterTestFixture.create(database,
            EncounterTestFixture.registry(yamlLoader(), List.of("rescue.yml")), spawner);
    private CompletableFuture<Void> leave;
    private CompletableFuture<Boolean> rejoin;
    private boolean deferredDuringDispatch;

    @BeforeEach
    void registerDefinitionsAndObserver() {
        fixture.registrar.registerDefinitions();
        fixture.eventBus.register(this);
    }

    @Nested
    class YamlDefinition {

        @Test
        void loadsTheDefaultAndPersistsCompletionAcrossRejoin() {
            // Arrange
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isEqualTo(1);
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();
            var initial = fixture.player.encounterCache.get(player, RESCUE);
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();
            UUID entity = fixture.sessions.findSession(RESCUE).orElseThrow().entityIds().iterator().next();

            // Act
            fixture.sessions.enemyDefeated(entity);
            fixture.player.persistence.saveAndRemove(player).join();
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();

            // Assert
            assertThat(initial).contains(EncounterStatus.INCOMPLETE);
            assertThat(fixture.player.encounterCache.get(player, RESCUE)).contains(EncounterStatus.COMPLETED);
            assertThat(fixture.player.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.COMPLETED);
        }
    }

    @Nested
    class PlayerLeaving {

        @Test
        void domainPlayerLeftPersistsTheQueuedOutcomeBeforeCacheRemoval() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();

            // Act
            fixture.eventBus.post(new PlayerLeftEvent(player));

            // Assert
            assertThat(fixture.player.encounterCache.getAll(player).statuses()).isEmpty();
            assertThat(fixture.player.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.FAILED);
            assertThat(spawner.spawnedEntities()).isEmpty();
        }

        @Test
        void rejoinWhileTheResultIsQueuedSavesTheOldOutcomeBeforeNewCachePublication() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();

            // Act
            fixture.eventBus.post("leave-and-rejoin");

            // Assert
            assertThat(deferredDuringDispatch).isTrue();
            assertThat(leave).isCompleted();
            assertThat(rejoin.join()).isTrue();
            assertThat(fixture.player.encounterCache.get(player, RESCUE)).contains(EncounterStatus.FAILED);
            assertThat(fixture.player.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.FAILED);
        }
    }

    @Nested
    class StaleSessions {

        @Test
        void lateOldSessionEventDoesNotModifyTheReloadedPlayer() {
            // Arrange
            var old = PlayerLogins.join(fixture.player.coordinator, player);
            PlayerLogins.load(fixture.player.persistence, old).join();
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();
            UUID oldSession = fixture.sessions.findSession(RESCUE).orElseThrow().id();
            fixture.player.persistence.saveAndRemove(player).join();
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();

            // Act
            fixture.eventBus.post(new EncounterFinishedEvent(oldSession, player, RESCUE,
                    old.generation(), EncounterOutcome.COMPLETED));

            // Assert
            assertThat(fixture.player.encounterCache.get(player, RESCUE)).contains(EncounterStatus.FAILED);
            assertThat(fixture.player.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.FAILED);
        }

        @Test
        void oldLeaveGenerationDoesNotStopANewAttempt() {
            // Arrange
            var old = PlayerLogins.join(fixture.player.coordinator, player);
            PlayerLogins.load(fixture.player.persistence, old).join();
            fixture.player.persistence.saveAndRemove(player).join();
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();
            UUID currentSession = fixture.sessions.findSession(RESCUE).orElseThrow().id();

            // Act
            fixture.sessions.stopForPlayer(player, old.generation()).toCompletableFuture().join();

            // Assert
            assertThat(fixture.sessions.findSession(RESCUE)).get()
                    .extracting(session -> session.id()).isEqualTo(currentSession);
            assertThat(fixture.player.encounterCache.get(player, RESCUE)).contains(EncounterStatus.INCOMPLETE);
        }
    }

    @Nested
    class Shutdown {

        @Test
        void savesTheFailureBeforeWaitingForEntityCleanup() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player).join();
            fixture.sessions.start(player, NpcId.of("farmer"), RESCUE).toCompletableFuture().join();
            CompletableFuture<Void> removal = new CompletableFuture<>();
            doReturn(removal).when(spawner).remove(any());

            // Act
            fixture.shutdown.preDestroy();

            // Assert
            assertThat(removal).isNotDone();
            assertThat(fixture.player.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.FAILED);
            assertThat(fixture.player.encounterCache.get(player, RESCUE)).contains(EncounterStatus.FAILED);
            removal.complete(null);
            assertThat(fixture.sessions.findSession(RESCUE)).isEmpty();
        }
    }

    @Subscribe
    public void onRejoin(String ignored) {
        leave = fixture.player.persistence.saveAndRemove(player);
        rejoin = PlayerLogins.joinAndLoad(fixture.player.coordinator, fixture.player.persistence, player);
        deferredDuringDispatch = !leave.isDone() && !rejoin.isDone();
    }

    private static EncounterLoader yamlLoader() {
        var parser = new EncounterParserYamlImpl();
        return names -> List.of(parser.parse(new ByteArrayInputStream(
                RESCUE_YAML.getBytes(StandardCharsets.UTF_8))));
    }
}
