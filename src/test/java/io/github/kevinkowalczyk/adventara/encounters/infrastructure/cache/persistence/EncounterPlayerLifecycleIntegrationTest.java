package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.UUID;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Encounter outcomes through the real player-data lifecycle and a per-test SQLite database. */
class EncounterPlayerLifecycleIntegrationTest {

    private static final EncounterId RESCUE = EncounterId.of("rescue");
    private static final EncounterId GUARD = EncounterId.of("guard");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DSLContext dsl = database.dsl();
    private final PlayerDataPersistenceFixture fixture = PlayerDataPersistenceFixture.create(database);
    private final UUID player = UUID.randomUUID();

    EncounterPlayerLifecycleIntegrationTest() {
        fixture.daos.encounterDefinitions.upsert(new EncounterDefinitionRecord(RESCUE.value()));
        fixture.daos.encounterDefinitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
    }

    @Nested
    class JoinLeaveRejoin {

        @Test
        void roundTripsTheUpdatedOutcomeThroughTheDatabase() {
            // Arrange
            fixture.daos.encounters.savePlayer(new PlayerEncounterStatuses(player,
                    Map.of(RESCUE, EncounterStatus.FAILED)));

            // Act
            boolean initialLoad = PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();
            Map<EncounterId, EncounterStatus> initialStatuses = fixture.encounterCache.getAll(player).statuses();
            fixture.encounterCache.put(player, RESCUE, EncounterStatus.COMPLETED);
            fixture.persistence.saveAndRemove(player).join();
            Map<EncounterId, EncounterStatus> afterLeave = fixture.encounterCache.getAll(player).statuses();
            boolean rejoined = PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();

            // Assert
            assertThat(initialLoad).isTrue();
            assertThat(initialStatuses).containsExactlyInAnyOrderEntriesOf(
                    Map.of(RESCUE, EncounterStatus.FAILED, GUARD, EncounterStatus.INCOMPLETE));
            assertThat(afterLeave).isEmpty();
            assertThat(rejoined).isTrue();
            assertThat(fixture.encounterCache.getAll(player).statuses()).containsExactlyInAnyOrderEntriesOf(
                    Map.of(RESCUE, EncounterStatus.COMPLETED, GUARD, EncounterStatus.INCOMPLETE));
            assertThat(fixture.playerData.isDirty(player)).isFalse();
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isEqualTo(2);
        }
    }

    @Nested
    class CleanJoinLeave {

        @Test
        void loadsDefaultsWithoutPersistingStatusRows() {
            // Arrange
            // Act
            PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();
            Map<EncounterId, EncounterStatus> loaded = fixture.encounterCache.getAll(player).statuses();
            fixture.persistence.saveAndRemove(player).join();

            // Assert
            assertThat(loaded).containsExactlyInAnyOrderEntriesOf(
                    Map.of(RESCUE, EncounterStatus.INCOMPLETE, GUARD, EncounterStatus.INCOMPLETE));
            assertThat(fixture.encounterCache.getAll(player).statuses()).isEmpty();
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
        }
    }

    @Nested
    class DirtySave {

        @Test
        void persistsOutcomesWithoutUnloadingTheActivePlayer() {
            // Arrange
            PlayerLogins.joinAndLoad(fixture.coordinator, fixture.persistence, player).join();
            fixture.encounterCache.put(player, RESCUE, EncounterStatus.COMPLETED);

            // Act
            fixture.persistence.saveDirtyPlayers().join();

            // Assert
            assertThat(fixture.daos.encounters.readPlayerEncounters(player).statuses())
                    .containsEntry(RESCUE, EncounterStatus.COMPLETED);
            assertThat(fixture.encounterCache.get(player, RESCUE)).contains(EncounterStatus.COMPLETED);
            assertThat(fixture.playerData.isDirty(player)).isFalse();
        }
    }
}
