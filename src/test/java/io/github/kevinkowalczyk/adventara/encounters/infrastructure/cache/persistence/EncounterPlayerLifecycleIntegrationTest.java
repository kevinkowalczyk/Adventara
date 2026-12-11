package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataIntegrationTestConfig;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("player-data-persistence-test")
@ContextConfiguration(classes = PlayerDataIntegrationTestConfig.class)
class EncounterPlayerLifecycleIntegrationTest extends DatabaseIntegrationTest {
    private final UUID player = UUID.randomUUID();
    @Autowired
    private EncounterCache cache;
    @Autowired
    private EncounterDao dao;
    @Autowired
    private EncounterDefinitionRepository definitions;
    @Autowired
    private PlayerDataPersistenceService lifecycle;

    @Autowired
    private PlayerLoadCoordinator playerLoads;
    @Autowired
    private PlayerDataCache dirty;

    @BeforeEach
    void setUp() {
        cache.getAllCached().forEach(snapshot -> lifecycle.remove(snapshot.player()));
        dirty.clear();
        definitions.upsert(new EncounterDefinitionRecord("rescue"));
        definitions.upsert(new EncounterDefinitionRecord("guard"));
    }

    @Test
    void joinLeaveRejoin_ShouldRoundTripUpdatedOutcomeThroughDatabase() {
        // Arrange
        dao.savePlayer(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED)));
        // Act
        var initialLoad = PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        Map<EncounterId, EncounterStatus> initialStatuses = cache.getAll(player).statuses();
        cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
        lifecycle.saveAndRemove(player).join();
        Map<EncounterId, EncounterStatus> afterLeave = cache.getAll(player).statuses();
        var rejoined = PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        // Assert
        assertThat(initialLoad).isTrue();
        assertThat(initialStatuses).containsExactlyInAnyOrderEntriesOf(
                Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED, EncounterId.of("guard"), EncounterStatus.INCOMPLETE));
        assertThat(afterLeave).isEmpty();
        assertThat(rejoined).isTrue();
        assertThat(cache.getAll(player).statuses()).containsExactlyInAnyOrderEntriesOf(
                Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED, EncounterId.of("guard"), EncounterStatus.INCOMPLETE));
        assertThat(dirty.isDirty(player)).isFalse();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isEqualTo(2);
    }

    @Test
    void cleanJoinLeave_ShouldLoadDefaultsWithoutPersistingStatusRows() {
        // Arrange
        // Act
        PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        Map<EncounterId, EncounterStatus> loaded = cache.getAll(player).statuses();
        lifecycle.saveAndRemove(player).join();
        // Assert
        assertThat(loaded).containsExactlyInAnyOrderEntriesOf(
                Map.of(EncounterId.of("rescue"), EncounterStatus.INCOMPLETE, EncounterId.of("guard"), EncounterStatus.INCOMPLETE));
        assertThat(cache.getAll(player).statuses()).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
    }

    @Test
    void dirtySave_ShouldPersistEncounterOutcomesWithoutUnloadingActivePlayer() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
        // Act
        lifecycle.saveDirtyPlayers().join();
        // Assert
        assertThat(dao.readPlayerEncounters(player).statuses()).containsEntry(EncounterId.of("rescue"), EncounterStatus.COMPLETED);
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
        assertThat(dirty.isDirty(player)).isFalse();
    }
}
