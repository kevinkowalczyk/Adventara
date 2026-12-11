package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.database.ExplorationDao;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PlayerDiscoveryPersistenceServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("b9cb64b9-f9de-4246-88fd-acb34587c529");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("4d69416f-b71a-497a-b13e-e817b5313592");
    private static final WorldId OVERWORLD_ID = WorldId.of(UUID.fromString("b43df936-eeb0-47f7-94a9-753a97592f10"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("408d9f2d-c865-4b4a-80b5-3895868033b0"));
    private static final StructureDiscovery ANCIENT_CITY =
            new StructureDiscovery(StructureType.ANCIENT_CITY, 42L);
    private static final StructureDiscovery VILLAGE =
            new StructureDiscovery(StructureType.VILLAGE, 84L);

    private PlayerDiscoveryCache discoveryCache;
    private ExplorationDao explorationDao;
    private PlayerDiscoveryPersistenceService persistenceService;

    @BeforeEach
    void setUp() {
        discoveryCache = new PlayerDiscoveryCache(new io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache());
        explorationDao = mock(ExplorationDao.class);
        persistenceService = new PlayerDiscoveryPersistenceService(
                discoveryCache,
                explorationDao,
                DatabaseWorkers.inline()
        );
    }

    @Nested
    class PrepareLoad {

        @Test
        void defersAndReplacesCachedDiscoveries() {
            // Arrange
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
            when(explorationDao.getAll(PLAYER_ID))
                    .thenReturn(new PlayerDiscoveries(PLAYER_ID, Map.of(OTHER_WORLD_ID, Set.of(VILLAGE))));

            // Act
            PreparedPlayerDataLoad preparedLoad = persistenceService.prepareLoad(PLAYER_ID).join();

            // Assert
            assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                    .as("database query alone must not mutate the cache before coordination")
                    .containsEntry(OVERWORLD_ID, Set.of(ANCIENT_CITY));

            // Act
            preparedLoad.apply();

            // Assert
            assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                    .as("applying a load should replace stale discoveries with database state")
                    .containsOnlyKeys(OTHER_WORLD_ID)
                    .containsEntry(OTHER_WORLD_ID, Set.of(VILLAGE));
        }

        @Test
        void completesExceptionallyWhenTheDatabaseReadFails() {
            // Arrange
            IllegalStateException databaseFailure = new IllegalStateException("database unavailable");
            when(explorationDao.getAll(PLAYER_ID)).thenThrow(databaseFailure);

            // Act & Assert
            assertThatThrownBy(() -> persistenceService.prepareLoad(PLAYER_ID).join())
                    .as("load failures should propagate to the player-data coordinator")
                    .isInstanceOf(CompletionException.class)
                    .hasCause(databaseFailure);
        }
    }

    @Nested
    class SavePlayer {

        @Test
        void persistsEachWorldSnapshot() {
            // Arrange
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
            discoveryCache.add(PLAYER_ID, OTHER_WORLD_ID, VILLAGE);

            // Act
            persistenceService.savePlayer(PLAYER_ID);

            // Assert
            verify(explorationDao).insertAll(PLAYER_ID, OVERWORLD_ID, Set.of(ANCIENT_CITY));
            verify(explorationDao).insertAll(PLAYER_ID, OTHER_WORLD_ID, Set.of(VILLAGE));
        }

        @Test
        void doesNotAccessTheDatabaseWithoutDiscoveries() {
            // Act
            persistenceService.savePlayer(PLAYER_ID);

            // Assert
            verifyNoInteractions(explorationDao);
        }
    }

    @Nested
    class SaveAll {

        @Test
        void continuesAndAggregatesFailures() {
            // Arrange
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
            discoveryCache.add(OTHER_PLAYER_ID, OTHER_WORLD_ID, VILLAGE);
            IllegalStateException databaseFailure = new IllegalStateException("database unavailable");
            doThrow(databaseFailure)
                    .when(explorationDao)
                    .insertAll(eq(PLAYER_ID), eq(OVERWORLD_ID), any());

            // Act & Assert
            assertThatThrownBy(persistenceService::saveAll)
                    .as("one failed player save should be reported after all snapshots were attempted")
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Failed to save discoveries for one or more players")
                    .satisfies(exception -> assertThat(exception.getSuppressed())
                            .containsExactly(databaseFailure));

            // Assert
            verify(explorationDao).insertAll(OTHER_PLAYER_ID, OTHER_WORLD_ID, Set.of(VILLAGE));
        }
    }

    @Nested
    class UnloadPlayer {

        @Test
        void removesOnlyTheSelectedPlayer() {
            // Arrange
            discoveryCache.add(PLAYER_ID, OVERWORLD_ID, ANCIENT_CITY);
            discoveryCache.add(OTHER_PLAYER_ID, OTHER_WORLD_ID, VILLAGE);

            // Act
            persistenceService.unloadPlayer(PLAYER_ID);

            // Assert
            assertThat(discoveryCache.getAll(PLAYER_ID).byWorld())
                    .as("unloaded player should be removed from memory")
                    .isEmpty();
            assertThat(discoveryCache.getAll(OTHER_PLAYER_ID).byWorld())
                    .as("unloading one player must not affect another player")
                    .containsEntry(OTHER_WORLD_ID, Set.of(VILLAGE));
        }
    }
}
