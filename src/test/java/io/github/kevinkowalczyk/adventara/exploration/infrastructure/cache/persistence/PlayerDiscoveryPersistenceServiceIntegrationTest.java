package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.StructureKeys;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDao;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Verifies the complete discovery cache-to-database round trip using the real
 * SQLite schema and jOOQ DAO implementation, wired by hand without Spring.
 */
class PlayerDiscoveryPersistenceServiceIntegrationTest {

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

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DatabaseWorker worker = DatabaseWorkers.inline();
    private final PlayerDataCache playerDataCache = new PlayerDataCache();
    private final PlayerDiscoveryCache discoveryCache = new PlayerDiscoveryCache(playerDataCache);
    private final ExplorationDao explorationDao = new TestDaos(database).exploration;
    private final PlayerDiscoveryPersistenceService persistenceService = new PlayerDiscoveryPersistenceService(
            discoveryCache, explorationDao, new DatabaseTransactions(database.dsl(), worker), worker);

    @Nested
    class SaveUnloadAndLoad {

        @Test
        void restoresTheDiscoveriesWithoutMarkingThePlayerDirty() {
            // Arrange
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
            discoveryCache.add(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);

            // Act
            worker.call(() -> {
                persistenceService.savePlayer(PLAYER_ID);
                return null;
            });
            persistenceService.unloadPlayer(PLAYER_ID);
            persistenceService.prepareLoad(PLAYER_ID).join().apply();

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
    }

    @Nested
    class LoadPlayer {

        @Test
        void replacesStaleCachedDiscoveries() {
            // Arrange
            explorationDao.insert(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);

            // Act
            persistenceService.prepareLoad(PLAYER_ID).join().apply();

            // Assert
            assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                    .as("authoritative database load should discard stale cache state")
                    .containsOnlyKeys(OTHER_WORLD_ID)
                    .containsEntry(OTHER_WORLD_ID, Set.of(VILLAGE));
        }
    }
}
