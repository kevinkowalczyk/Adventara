package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.StructureKeys;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDao;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataIntegrationTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the complete discovery cache-to-database round trip using the real
 * SQLite schema and jOOQ DAO implementation.
 */
@ActiveProfiles("player-data-persistence-test")
@ContextConfiguration(classes = PlayerDataIntegrationTestConfig.class)
class PlayerDiscoveryPersistenceServiceIntegrationTest extends DatabaseIntegrationTest {

    private static final UUID PLAYER_ID = UUID.fromString("dc238351-19ba-409b-a216-d206946320ec");
    private static final WorldId OVERWORLD_ID = WorldId.of(UUID.fromString("4d7e7cd6-525d-4a9b-b1fd-0ea514ac56b3"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("fd2daf04-ac49-4835-8723-ab0ff393f2a8"));
    private static final StructureDiscovery ANCIENT_CITY = new StructureDiscovery(
            StructureType.ANCIENT_CITY,
            StructureKeys.of(-128, 256)
    );
    private static final StructureDiscovery VILLAGE = new StructureDiscovery(
            StructureType.VILLAGE,
            StructureKeys.of(512, -1_024)
    );

    @Autowired
    private PlayerDiscoveryPersistenceService persistenceService;

    @Autowired
    private PlayerDiscoveryCache discoveryCache;

    @Autowired
    private ExplorationDao explorationDao;

    @Autowired
    private PlayerDataCache playerDataCache;

    @BeforeEach
    void clearCaches() {
        discoveryCache.getAllCached().forEach(snapshot -> discoveryCache.remove(snapshot.player()));
        playerDataCache.clear();
    }

    @Test
    void saveUnloadAndLoad_ShouldRestoreDiscoveriesWithoutMarkingPlayerDirty() {
        // Arrange
        discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
        discoveryCache.add(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);

        // Act
        persistenceService.savePlayer(PLAYER_ID);
        persistenceService.unloadPlayer(PLAYER_ID);
        persistenceService.loadPlayer(PLAYER_ID).join();

        // Assert
        assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                .as("saved discoveries should survive unload and be restored by player load")
                .containsOnlyKeys(OVERWORLD_ID, OTHER_WORLD_ID)
                .containsEntry(OVERWORLD_ID, Set.of(ANCIENT_CITY))
                .containsEntry(OTHER_WORLD_ID, Set.of(VILLAGE));
        assertThat(playerDataCache.isDirty(PLAYER_ID))
                .as("loading persisted discoveries must not create an autosave change")
                .isFalse();
    }

    @Test
    void loadPlayer_ShouldReplaceStaleCachedDiscoveries() {
        // Arrange
        explorationDao.insert(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);
        discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);

        // Act
        persistenceService.loadPlayer(PLAYER_ID).join();

        // Assert
        assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                .as("authoritative database load should discard stale cache state")
                .containsOnlyKeys(OTHER_WORLD_ID)
                .containsEntry(OTHER_WORLD_ID, Set.of(VILLAGE));
    }
}
