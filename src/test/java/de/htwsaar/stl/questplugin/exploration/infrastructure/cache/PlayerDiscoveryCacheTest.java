package de.htwsaar.stl.questplugin.exploration.infrastructure.cache;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlayerDiscoveryCacheTest {

    private static final UUID PLAYER_ID = UUID.fromString("3c7f5d9d-df49-45a8-a7f4-616b72fda064");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("288859e5-088f-4c87-9719-ac5aa8674399");
    private static final UUID WORLD_ID = UUID.fromString("aa342478-6031-48a1-8967-3af82e9660bb");
    private static final UUID OTHER_WORLD_ID = UUID.fromString("68e995f5-5467-409d-9a69-13f4ce7e7b6e");
    private static final long STRUCTURE_KEY = 42L;
    private static final StructureDiscovery ANCIENT_CITY =
            new StructureDiscovery(StructureType.ANCIENT_CITY, STRUCTURE_KEY);

    private PlayerDiscoveryCache cache;

    @BeforeEach
    void setUp() {
        cache = new PlayerDiscoveryCacheImpl();
    }

    @Test
    void add_ShouldReturnTrueOnlyForFirstDiscovery() {
        assertThat(cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY))
                .as("first encounter should create a discovery")
                .isTrue();
        assertThat(cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY))
                .as("same player should not discover the same structure twice")
                .isFalse();
    }

    @Test
    void add_ShouldScopeDiscoveryByPlayerWorldAndType() {
        cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        assertThat(cache.add(OTHER_PLAYER_ID, WORLD_ID, ANCIENT_CITY))
                .as("another player should discover the structure independently")
                .isTrue();
        assertThat(cache.add(PLAYER_ID, OTHER_WORLD_ID, ANCIENT_CITY))
                .as("same coordinates in another world should be independent")
                .isTrue();
        assertThat(cache.add(
                PLAYER_ID,
                WORLD_ID,
                new StructureDiscovery(StructureType.VILLAGE, STRUCTURE_KEY)
        ))
                .as("structure type should be part of discovery identity")
                .isTrue();
    }

    @Test
    void addAll_ShouldLoadDiscoveriesWithoutRetainingCallerSet() {
        Set<StructureDiscovery> loaded = new HashSet<>();
        loaded.add(ANCIENT_CITY);

        cache.addAll(PLAYER_ID, WORLD_ID, loaded);
        loaded.clear();

        assertThat(cache.getAll(PLAYER_ID))
                .as("loaded discoveries should remain after caller mutates source set")
                .containsEntry(WORLD_ID, Set.of(ANCIENT_CITY));
        assertThat(cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY))
                .as("loaded discovery should prevent a duplicate event later")
                .isFalse();
    }

    @Test
    void getAll_ShouldReturnDeepImmutableSnapshot() {
        cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        Map<UUID, Set<StructureDiscovery>> snapshot = cache.getAll(PLAYER_ID);

        assertThatThrownBy(() -> snapshot.put(OTHER_WORLD_ID, Set.of()))
                .as("world map snapshot should be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.get(WORLD_ID).clear())
                .as("discovery set snapshot should be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void replaceAll_ShouldReplaceStaleDiscoveriesAndCopyInput() {
        // Arrange
        StructureDiscovery village = new StructureDiscovery(StructureType.VILLAGE, STRUCTURE_KEY + 1);
        cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);
        Set<StructureDiscovery> loadedDiscoveries = new HashSet<>(Set.of(village));
        Map<UUID, Set<StructureDiscovery>> loadedByWorld = new HashMap<>();
        loadedByWorld.put(OTHER_WORLD_ID, loadedDiscoveries);

        // Act
        cache.replaceAll(PLAYER_ID, loadedByWorld);
        loadedDiscoveries.clear();
        loadedByWorld.clear();

        // Assert
        assertThat(cache.getAll(PLAYER_ID))
                .as("database load should replace stale cache data without retaining mutable input")
                .containsOnlyKeys(OTHER_WORLD_ID)
                .containsEntry(OTHER_WORLD_ID, Set.of(village));
    }

    @Test
    void getAllCached_ShouldReturnDeepImmutableSnapshot() {
        // Arrange
        cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        // Act
        Map<UUID, Map<UUID, Set<StructureDiscovery>>> snapshot = cache.getAllCached();

        // Assert
        assertThatThrownBy(() -> snapshot.put(OTHER_PLAYER_ID, Map.of()))
                .as("player map snapshot should be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.get(PLAYER_ID).put(OTHER_WORLD_ID, Set.of()))
                .as("world map snapshot should be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.get(PLAYER_ID).get(WORLD_ID).clear())
                .as("nested discovery set snapshot should be immutable")
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void remove_ShouldReturnSnapshotAndClearOnlySelectedPlayer() {
        cache.add(PLAYER_ID, WORLD_ID, ANCIENT_CITY);
        cache.add(OTHER_PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        Map<UUID, Set<StructureDiscovery>> removed = cache.remove(PLAYER_ID);

        assertThat(removed)
                .as("removed data should remain available for logout persistence")
                .containsEntry(WORLD_ID, Set.of(ANCIENT_CITY));
        assertThat(cache.getAll(PLAYER_ID))
                .as("removed player should no longer be cached")
                .isEmpty();
        assertThat(cache.getAll(OTHER_PLAYER_ID))
                .as("removing one player should not affect another")
                .containsEntry(WORLD_ID, Set.of(ANCIENT_CITY));
    }
}
