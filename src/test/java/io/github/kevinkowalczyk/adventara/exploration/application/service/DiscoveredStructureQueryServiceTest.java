package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DiscoveredStructureQueryServiceTest {
    private final UUID player = UUID.randomUUID();
    private final WorldId world = WorldId.of(UUID.randomUUID());
    private final DiscoveryStore store = mock(DiscoveryStore.class);
    private final DiscoveredStructureQueryService query =
            new DiscoveredStructureQueryService(store);

    @Test
    void returnsAnImmutableSnapshotIndependentOfLaterStoreChanges() {
        // Arrange
        StructureDiscovery discovery = new StructureDiscovery(StructureType.VILLAGE, 1);
        Set<StructureDiscovery> structures = new HashSet<>(Set.of(discovery));
        Map<WorldId, Set<StructureDiscovery>> stored = new HashMap<>(Map.of(world, structures));
        when(store.getAll(player)).thenReturn(new PlayerDiscoveries(player, stored));

        // Act
        var snapshot = query.discoveriesOf(player).byWorld();
        structures.clear();
        stored.clear();

        // Assert
        assertThat(snapshot).containsOnlyKeys(world);
        assertThat(snapshot.get(world)).containsExactly(discovery);
        assertThatThrownBy(() -> snapshot.put(WorldId.of(UUID.randomUUID()), Set.of()))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> snapshot.get(world).clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void isEmptyForUnknownPlayers() {
        // Arrange
        when(store.getAll(player)).thenReturn(PlayerDiscoveries.empty(player));

        // Act
        var byWorld = query.discoveriesOf(player).byWorld();

        // Assert
        assertThat(byWorld).isEmpty();
    }
}
