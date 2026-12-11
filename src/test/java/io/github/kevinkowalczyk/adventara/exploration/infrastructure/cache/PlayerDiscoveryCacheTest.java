package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerDiscoveryCacheTest {

    private static final UUID PLAYER_ID = UUID.fromString("3c7f5d9d-df49-45a8-a7f4-616b72fda064");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("288859e5-088f-4c87-9719-ac5aa8674399");
    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("aa342478-6031-48a1-8967-3af82e9660bb"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("68e995f5-5467-409d-9a69-13f4ce7e7b6e"));
    private static final long STRUCTURE_KEY = 42L;
    private static final StructureDiscovery ANCIENT_CITY =
            new StructureDiscovery(StructureType.ANCIENT_CITY, STRUCTURE_KEY);

    private PlayerDiscoveryCache cache;

    @BeforeEach
    void setUp() {
        cache = new PlayerDiscoveryCache(new io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache());
    }

    @Nested
    class Add {

        @Test
        void returnsTrueOnlyForTheFirstDiscovery() {
            // Act
            boolean firstDiscovery = cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);
            boolean repeatedDiscovery = cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

            // Assert
            assertThat(firstDiscovery)
                    .as("first encounter should create a discovery")
                    .isTrue();
            assertThat(repeatedDiscovery)
                    .as("same player should not discover the same structure twice")
                    .isFalse();
        }

        @Test
        void scopesDiscoveryByPlayerWorldAndType() {
            // Arrange
            cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

            // Act
            boolean otherPlayer = cache.add(OTHER_PLAYER_ID, WORLD_ID, ANCIENT_CITY);
            boolean otherWorld = cache.add(PLAYER_ID, OTHER_WORLD_ID, ANCIENT_CITY);
            boolean otherType = cache.add(
                    PLAYER_ID,
                    WORLD_ID,
                    new StructureDiscovery(StructureType.VILLAGE, STRUCTURE_KEY)
            );

            // Assert
            assertThat(otherPlayer)
                    .as("another player should discover the structure independently")
                    .isTrue();
            assertThat(otherWorld)
                    .as("same coordinates in another world should be independent")
                    .isTrue();
            assertThat(otherType)
                    .as("structure type should be part of discovery identity")
                    .isTrue();
        }
    }

    @Nested
    class GetAll {

        @Test
        void returnsDeepImmutableSnapshot() {
            // Arrange
            cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

            // Act
            Map<WorldId, Set<StructureDiscovery>> snapshot = cache.getAll(PLAYER_ID).byWorld();

            // Assert
            assertThatThrownBy(() -> snapshot.put(OTHER_WORLD_ID, Set.of()))
                    .as("world map snapshot should be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> snapshot.get(WORLD_ID).clear())
                    .as("discovery set snapshot should be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class ReplaceAll {

        @Test
        void replacesStaleDiscoveriesAndCopiesInput() {
            // Arrange
            StructureDiscovery village = new StructureDiscovery(StructureType.VILLAGE, STRUCTURE_KEY + 1);
            cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);
            Set<StructureDiscovery> loadedDiscoveries = new HashSet<>(Set.of(village));
            Map<WorldId, Set<StructureDiscovery>> loadedByWorld = new HashMap<>();
            loadedByWorld.put(OTHER_WORLD_ID, loadedDiscoveries);

            // Act
            cache.replaceAll(new PlayerDiscoveries(PLAYER_ID, loadedByWorld));
            loadedDiscoveries.clear();
            loadedByWorld.clear();

            // Assert
            assertThat(cache.getAll(PLAYER_ID).byWorld())
                    .as("database load should replace stale cache data without retaining mutable input")
                    .containsOnlyKeys(OTHER_WORLD_ID)
                    .containsEntry(OTHER_WORLD_ID, Set.of(village));
        }
    }

    @Nested
    class GetAllCached {

        @Test
        void returnsDeepImmutableSnapshot() {
            // Arrange
            cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

            // Act
            List<PlayerDiscoveries> snapshot = cache.getAllCached();

            // Assert
            assertThatThrownBy(() -> snapshot.add(new PlayerDiscoveries(OTHER_PLAYER_ID, Map.of())))
                    .as("player map snapshot should be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> snapshot.getFirst().byWorld().put(OTHER_WORLD_ID, Set.of()))
                    .as("world map snapshot should be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> snapshot.getFirst().byWorld().get(WORLD_ID).clear())
                    .as("nested discovery set snapshot should be immutable")
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Remove {

        @Test
        void returnsSnapshotAndClearsOnlyTheSelectedPlayer() {
            // Arrange
            cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);
            cache.add(OTHER_PLAYER_ID, WORLD_ID, ANCIENT_CITY);

            // Act
            Map<WorldId, Set<StructureDiscovery>> removed = cache.remove(PLAYER_ID).byWorld();

            // Assert
            assertThat(removed)
                    .as("removed data should remain available for logout persistence")
                    .containsEntry(WORLD_ID, Set.of(ANCIENT_CITY));
            assertThat(cache.getAll(PLAYER_ID).byWorld())
                    .as("removed player should no longer be cached")
                    .isEmpty();
            assertThat(cache.getAll(OTHER_PLAYER_ID).byWorld())
                    .as("removing one player should not affect another")
                    .containsEntry(WORLD_ID, Set.of(ANCIENT_CITY));
        }
    }
}
