package io.github.kevinkowalczyk.adventara.exploration.infrastructure.database;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.StructureKeys;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepository;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static io.github.kevinkowalczyk.adventara.jooq.generated.tables.PlayerDiscoveredStructures.PLAYER_DISCOVERED_STRUCTURES;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises exploration persistence against the real SQLite schema. The
 * fixture uses two players, two worlds and keys outside the 32-bit range to
 * verify identity isolation and lossless storage of compact structure keys.
 */
@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class ExplorationDaoIntegrationTest extends DatabaseIntegrationTest {

    private static final UUID PLAYER_ID = UUID.fromString("8e4c2d94-c5ce-42c3-ab78-7c7de4d7590d");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("d8636169-149f-4e92-828e-7e9876898f42");
    private static final WorldId OVERWORLD_ID = WorldId.of(UUID.fromString("56b3046e-ddcd-4f21-b166-4997298951fa"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("4f1d23d7-c80c-4813-823b-658448ee2288"));

    private static final StructureDiscovery ANCIENT_CITY = new StructureDiscovery(
            StructureType.ANCIENT_CITY,
            StructureKeys.of(-29_999_999, 29_999_999)
    );
    private static final StructureDiscovery VILLAGE = new StructureDiscovery(
            StructureType.VILLAGE,
            StructureKeys.of(1_024, -2_048)
    );

    @Autowired
    private ExplorationDao explorationDao;

    @Autowired
    private PlayerRepository playerRepository;

    @Test
    void insert_ShouldPersistAndRestoreCompleteDiscovery() {
        // Act
        explorationDao.insert(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
        Optional<StructureDiscovery> persisted = explorationDao.get(
                PLAYER_ID,
                OVERWORLD_ID,
                ANCIENT_CITY.type(),
                ANCIENT_CITY.structureKey()
        );

        // Assert
        assertThat(persisted)
                .as("stored discovery should retain type and 64-bit structure key")
                .contains(ANCIENT_CITY);
    }

    @Test
    void insertAll_ShouldPersistEveryDiscoveryInWorld() {
        // Arrange
        Set<StructureDiscovery> discoveries = Set.of(ANCIENT_CITY, VILLAGE);

        // Act
        explorationDao.insertAll(PLAYER_ID, OVERWORLD_ID, discoveries);
        Set<StructureDiscovery> persisted = explorationDao.getAll(PLAYER_ID, OVERWORLD_ID);

        // Assert
        assertThat(persisted)
                .as("bulk save should persist every discovery from the snapshot")
                .containsExactlyInAnyOrderElementsOf(discoveries);
    }

    @Test
    void insert_ShouldBeIdempotentForExistingDiscovery() {
        // Arrange
        explorationDao.insert(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);

        // Act
        explorationDao.insert(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);

        // Assert
        assertThat(dsl.fetchCount(PLAYER_DISCOVERED_STRUCTURES))
                .as("saving the same discovery repeatedly should keep one database row")
                .isEqualTo(1);
    }

    @Test
    void insertAll_ShouldBeIdempotentForExistingSnapshot() {
        // Arrange
        Set<StructureDiscovery> discoveries = Set.of(ANCIENT_CITY, VILLAGE);
        explorationDao.insertAll(PLAYER_ID, OVERWORLD_ID, discoveries);

        // Act
        explorationDao.insertAll(PLAYER_ID, OVERWORLD_ID, discoveries);

        // Assert
        assertThat(explorationDao.getAll(PLAYER_ID, OVERWORLD_ID))
                .as("repeated bulk save should retain one row per discovery")
                .containsExactlyInAnyOrderElementsOf(discoveries);
        assertThat(dsl.fetchCount(PLAYER_DISCOVERED_STRUCTURES))
                .as("repeated bulk save should not duplicate database rows")
                .isEqualTo(discoveries.size());
    }

    @Test
    void getAll_ShouldIsolatePlayersAndWorlds() {
        // Arrange
        explorationDao.insert(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
        explorationDao.insert(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);
        explorationDao.insert(OTHER_PLAYER_ID, OVERWORLD_ID, VILLAGE);

        // Act
        Set<StructureDiscovery> persisted = explorationDao.getAll(PLAYER_ID, OVERWORLD_ID);

        // Assert
        assertThat(persisted)
                .as("query should return only discoveries of the requested player and world")
                .containsExactly(ANCIENT_CITY);
    }

    @Test
    void getAll_ShouldGroupLoadedDiscoveriesByWorld() {
        // Arrange
        explorationDao.insertAll(PLAYER_ID, OVERWORLD_ID, Set.of(ANCIENT_CITY, VILLAGE));
        explorationDao.insert(PLAYER_ID, OTHER_WORLD_ID, ANCIENT_CITY);
        explorationDao.insert(OTHER_PLAYER_ID, OVERWORLD_ID, VILLAGE);

        // Act
        Map<WorldId, Set<StructureDiscovery>> discoveriesByWorld = explorationDao.getAll(PLAYER_ID).byWorld();

        // Assert
        assertThat(discoveriesByWorld)
                .as("player load should restore discoveries grouped by their original worlds")
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        OVERWORLD_ID, Set.of(ANCIENT_CITY, VILLAGE),
                        OTHER_WORLD_ID, Set.of(ANCIENT_CITY)
                ));
    }

    @Test
    void get_ShouldRequireExactTypeAndStructureKey() {
        // Arrange
        explorationDao.insert(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);

        // Act
        Optional<StructureDiscovery> wrongType = explorationDao.get(
                PLAYER_ID,
                OVERWORLD_ID,
                StructureType.VILLAGE,
                ANCIENT_CITY.structureKey()
        );
        Optional<StructureDiscovery> wrongKey = explorationDao.get(
                PLAYER_ID,
                OVERWORLD_ID,
                ANCIENT_CITY.type(),
                VILLAGE.structureKey()
        );

        // Assert
        assertThat(wrongType)
                .as("same structure key with another type should not match")
                .isEmpty();
        assertThat(wrongKey)
                .as("same type with another structure key should not match")
                .isEmpty();
    }

    @Test
    void readsForUnknownPlayer_ShouldNotCreateDatabaseRows() {
        // Act
        Optional<StructureDiscovery> discovery = explorationDao.get(
                PLAYER_ID,
                OVERWORLD_ID,
                ANCIENT_CITY.type(),
                ANCIENT_CITY.structureKey()
        );
        Set<StructureDiscovery> discoveries = explorationDao.getAll(PLAYER_ID, OVERWORLD_ID);
        Map<WorldId, Set<StructureDiscovery>> discoveriesByWorld = explorationDao.getAll(PLAYER_ID).byWorld();

        // Assert
        assertThat(discovery)
                .as("single read for an unknown player should be empty")
                .isEmpty();
        assertThat(discoveries)
                .as("bulk read for an unknown player should be empty")
                .isEmpty();
        assertThat(discoveriesByWorld)
                .as("world-grouped read for an unknown player should be empty")
                .isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("read-only DAO operations should not create player rows")
                .isZero();
        assertThat(dsl.fetchCount(dsl.selectFrom("worlds")))
                .as("unknown-player reads should not create world rows")
                .isZero();
    }

    @Test
    void readsForUnknownWorld_ShouldNotCreateWorldRow() {
        // Arrange
        playerRepository.getOrCreate(PLAYER_ID);

        // Act
        Optional<StructureDiscovery> discovery = explorationDao.get(
                PLAYER_ID,
                OVERWORLD_ID,
                ANCIENT_CITY.type(),
                ANCIENT_CITY.structureKey()
        );
        Set<StructureDiscovery> discoveries = explorationDao.getAll(PLAYER_ID, OVERWORLD_ID);
        int persistedWorlds = dsl.fetchCount(dsl.selectFrom("worlds"));

        // Assert
        assertThat(discovery)
                .as("single read for an unknown world should be empty")
                .isEmpty();
        assertThat(discoveries)
                .as("bulk read for an unknown world should be empty")
                .isEmpty();
        assertThat(persistedWorlds)
                .as("read-only DAO operations should not create world rows")
                .isZero();
    }

    @Test
    void insertAll_ShouldDoNothingForEmptySnapshot() {
        // Arrange
        Set<StructureDiscovery> noDiscoveries = Set.of();

        // Act
        explorationDao.insertAll(PLAYER_ID, OVERWORLD_ID, noDiscoveries);

        // Assert
        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("empty discovery snapshot should not create a player row")
                .isZero();
        assertThat(dsl.fetchCount(dsl.selectFrom("worlds")))
                .as("empty discovery snapshot should not create a world row")
                .isZero();
        assertThat(dsl.fetchCount(PLAYER_DISCOVERED_STRUCTURES))
                .as("empty discovery snapshot should not create discovery rows")
                .isZero();
    }
}
