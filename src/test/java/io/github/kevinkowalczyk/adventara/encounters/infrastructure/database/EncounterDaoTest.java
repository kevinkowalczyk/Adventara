package io.github.kevinkowalczyk.adventara.encounters.infrastructure.database;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class EncounterDaoTest extends DatabaseIntegrationTest {
    private static final UUID PLAYER_ID =
            UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e1");
    private static final UUID OTHER_PLAYER_ID =
            UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e2");
    private static final EncounterId FARMER = EncounterId.of("farmer_rescue");
    private static final EncounterId GUARD = EncounterId.of("guard_rescue");

    @Autowired
    private EncounterDao dao;
    @Autowired
    private EncounterDefinitionRepository definitions;
    @Autowired
    private PlayerRepository players;

    @ParameterizedTest
    @EnumSource(EncounterStatus.class)
    void savePlayer_ShouldRoundTripEveryStatus(EncounterStatus status) {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        // Act
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, status)));
        // Assert
        assertThat(dao.readPlayerEncounters(PLAYER_ID).statuses()).containsExactlyEntriesOf(Map.of(FARMER, status));
        assertThat(players.findId(PLAYER_ID)).isPresent();
    }

    @Test
    void savePlayer_ShouldUpdateInsteadOfDuplicatingStatuses() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED)));
        // Act
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Assert
        assertThat(dao.readPlayerEncounters(PLAYER_ID).statuses())
                .containsEntry(FARMER, EncounterStatus.COMPLETED);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isOne();
    }

    @Test
    void savePlayer_ShouldRetainOmittedStatusesAndIgnoreUnknownKeys() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        definitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Act
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(GUARD, EncounterStatus.FAILED,
                EncounterId.of("unknown"), EncounterStatus.COMPLETED)));
        // Assert
        assertThat(dao.readPlayerEncounters(PLAYER_ID).statuses()).containsExactlyInAnyOrderEntriesOf(
                Map.of(FARMER, EncounterStatus.COMPLETED, GUARD, EncounterStatus.FAILED));
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isEqualTo(2);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isEqualTo(2);
    }

    @Test
    void emptyOrUnknownOnlySave_ShouldNotCreatePlayerOrOverwriteStatus() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        // Act
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(EncounterId.of("unknown"), EncounterStatus.COMPLETED)));
        // Assert
        assertThat(players.findId(PLAYER_ID)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
    }

    @Test
    void readPlayerEncounters_ShouldDefaultUnknownPlayerWithoutCreatingRows() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        definitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
        dao.savePlayer(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Act
        Map<EncounterId, EncounterStatus> statuses = dao.readPlayerEncounters(PLAYER_ID).statuses();
        // Assert
        assertThat(statuses).containsExactlyInAnyOrderEntriesOf(
                Map.of(FARMER, EncounterStatus.INCOMPLETE, GUARD, EncounterStatus.INCOMPLETE));
        assertThat(players.findId(PLAYER_ID)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isOne();
    }

    @Test
    void readPlayerEncounters_ShouldDefaultMissingStatusesForExistingPlayer() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        definitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED)));
        dao.savePlayer(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(GUARD, EncounterStatus.COMPLETED)));
        // Act
        Map<EncounterId, EncounterStatus> statuses = dao.readPlayerEncounters(PLAYER_ID).statuses();
        // Assert
        assertThat(statuses).containsExactlyInAnyOrderEntriesOf(
                Map.of(FARMER, EncounterStatus.FAILED, GUARD, EncounterStatus.INCOMPLETE));
    }

    @Test
    void readPlayerEncounters_ShouldReturnEmptyWithoutDefinitions() {
        // Arrange
        players.getOrCreate(PLAYER_ID);
        // Act
        var known = dao.readPlayerEncounters(PLAYER_ID).statuses();
        var unknown = dao.readPlayerEncounters(OTHER_PLAYER_ID).statuses();
        // Assert
        assertThat(known).isEmpty();
        assertThat(unknown).isEmpty();
        assertThat(players.findId(OTHER_PLAYER_ID)).isEmpty();
    }

    @Test
    void savePlayer_ShouldKeepPlayersIndependentForSameEncounter() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Act
        dao.savePlayer(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED)));
        // Assert
        assertThat(dao.readPlayerEncounters(PLAYER_ID).statuses())
                .containsEntry(FARMER, EncounterStatus.COMPLETED);
        assertThat(dao.readPlayerEncounters(OTHER_PLAYER_ID).statuses())
                .containsEntry(FARMER, EncounterStatus.FAILED);
    }

    @Test
    void readPlayerEncounters_ShouldReturnImmutableDetachedSnapshot() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED)));
        // Act
        Map<EncounterId, EncounterStatus> snapshot = dao.readPlayerEncounters(PLAYER_ID).statuses();
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Assert
        assertThat(snapshot).containsEntry(FARMER, EncounterStatus.FAILED);
        assertThatThrownBy(() -> snapshot.clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void savePlayer_ShouldRollBackWholeBatchIfAnInsertFails() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        definitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
        dsl.execute("""
                CREATE TRIGGER reject_second_encounter BEFORE INSERT ON encounter_status
                WHEN (SELECT COUNT(*) FROM encounter_status) > 0
                BEGIN SELECT RAISE(ABORT, 'simulated failure'); END
                """);
        try {
            // Act / Assert
            assertThatThrownBy(() -> dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.FAILED, GUARD, EncounterStatus.COMPLETED))))
                    .isInstanceOf(DataAccessException.class);
            assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
        } finally {
            dsl.execute("DROP TRIGGER reject_second_encounter");
        }
    }

    @Test
    void deletion_ShouldCascadeOnlyAssociatedStatuses() {
        // Arrange
        long farmerId = definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        definitions.upsert(new EncounterDefinitionRecord(GUARD.value()));
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED,
                GUARD, EncounterStatus.FAILED)));
        dao.savePlayer(new PlayerEncounterStatuses(OTHER_PLAYER_ID, Map.of(GUARD, EncounterStatus.COMPLETED)));
        // Act
        dsl.execute("DELETE FROM encounter_definitions WHERE id = ?", farmerId);
        dsl.execute("DELETE FROM players WHERE uuid = ?", OTHER_PLAYER_ID.toString());
        // Assert
        assertThat(dao.readPlayerEncounters(PLAYER_ID).statuses())
                .containsExactlyEntriesOf(Map.of(GUARD, EncounterStatus.FAILED));
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isOne();
    }

    @Test
    void schema_ShouldRejectInvalidStatusesDuplicatesAndMissingParents() {
        // Arrange
        long definitionId = definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        long playerId = players.getOrCreate(PLAYER_ID);
        dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, Map.of(FARMER, EncounterStatus.COMPLETED)));
        // Act / Assert
        assertThatThrownBy(() -> dsl.execute("""
                INSERT INTO encounter_status VALUES (?, 'FAILED', ?)
                """, playerId, definitionId)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> dsl.execute("""
                UPDATE encounter_status SET encounter_status = 'INCOMPLETED'
                """)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> dsl.execute("""
                INSERT INTO encounter_status VALUES (?, 'FAILED', ?)
                """, playerId + 100, definitionId)).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> dsl.execute("""
                INSERT INTO encounter_status VALUES (?, 'FAILED', ?)
                """, playerId, definitionId + 100)).isInstanceOf(DataAccessException.class);
    }

    @Test
    void nullArguments_ShouldBeRejectedBeforeAnyWrites() {
        // Arrange
        definitions.upsert(new EncounterDefinitionRecord(FARMER.value()));
        Map<EncounterId, EncounterStatus> nullStatus = new HashMap<>();
        nullStatus.put(FARMER, null);
        Map<EncounterId, EncounterStatus> nullKey = new HashMap<>();
        nullKey.put(null, EncounterStatus.FAILED);
        // Act / Assert
        assertThatThrownBy(() -> dao.savePlayer(new PlayerEncounterStatuses(null, Map.of())))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> dao.readPlayerEncounters(null).statuses())
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, null)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, nullStatus)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> dao.savePlayer(new PlayerEncounterStatuses(PLAYER_ID, nullKey)))
                .isInstanceOf(NullPointerException.class);
        assertThat(players.findId(PLAYER_ID)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
    }
}
