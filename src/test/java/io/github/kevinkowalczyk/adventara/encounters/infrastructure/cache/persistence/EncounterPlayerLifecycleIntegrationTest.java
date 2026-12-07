package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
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
        cache.getAllCached().keySet().forEach(lifecycle::remove);
        dirty.clear();
        definitions.upsert(new EncounterDefinitionRecord("rescue"));
        definitions.upsert(new EncounterDefinitionRecord("guard"));
    }

    @Test
    void joinLeaveRejoin_ShouldRoundTripUpdatedOutcomeThroughDatabase() {
        // Arrange
        dao.savePlayer(player, Map.of("rescue", EncounterStatus.FAILED));
        // Act
        var initialLoad = PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        Map<String, EncounterStatus> initialStatuses = cache.getAll(player);
        cache.put(player, "rescue", EncounterStatus.COMPLETED);
        lifecycle.saveAndRemove(player).join();
        Map<String, EncounterStatus> afterLeave = cache.getAll(player);
        var rejoined = PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        // Assert
        assertThat(initialLoad.applied()).isTrue();
        assertThat(initialStatuses).containsExactlyInAnyOrderEntriesOf(
                Map.of("rescue", EncounterStatus.FAILED, "guard", EncounterStatus.INCOMPLETE));
        assertThat(afterLeave).isEmpty();
        assertThat(rejoined.applied()).isTrue();
        assertThat(cache.getAll(player)).containsExactlyInAnyOrderEntriesOf(
                Map.of("rescue", EncounterStatus.COMPLETED, "guard", EncounterStatus.INCOMPLETE));
        assertThat(dirty.isDirty(player)).isFalse();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isEqualTo(2);
    }

    @Test
    void cleanJoinLeave_ShouldLoadDefaultsWithoutPersistingStatusRows() {
        // Arrange
        // Act
        PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        Map<String, EncounterStatus> loaded = cache.getAll(player);
        lifecycle.saveAndRemove(player).join();
        // Assert
        assertThat(loaded).containsExactlyInAnyOrderEntriesOf(
                Map.of("rescue", EncounterStatus.INCOMPLETE, "guard", EncounterStatus.INCOMPLETE));
        assertThat(cache.getAll(player)).isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_status"))).isZero();
    }

    @Test
    void dirtySave_ShouldPersistEncounterOutcomesWithoutUnloadingActivePlayer() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, lifecycle, player).join();
        cache.put(player, "rescue", EncounterStatus.COMPLETED);
        // Act
        lifecycle.saveDirtyPlayers().join();
        // Assert
        assertThat(dao.readPlayerEncounters(player)).containsEntry("rescue", EncounterStatus.COMPLETED);
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.COMPLETED);
        assertThat(dirty.isDirty(player)).isFalse();
    }
}
