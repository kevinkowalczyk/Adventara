package de.htwsaar.stl.adventara.exploration.infrastructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ExplorationServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("e761db2c-71b9-4790-882a-fb70bb29fcf4");
    private static final UUID WORLD_ID = UUID.fromString("9298de69-2142-4e2a-b90f-88f364f5e53d");
    private static final UUID OTHER_WORLD_ID = UUID.fromString("2ab9c02e-002b-4616-9d66-a4a11fc16fef");

    private static final long STRUCTURE_KEY = 987_654L;

    private static final StructureLocation ANCIENT_CITY =
            new StructureLocation(StructureType.ANCIENT_CITY, STRUCTURE_KEY);

    private PlayerDataCache playerDataCache;
    private RecordingDiscoveryListener eventListener;
    private ExplorationService service;

    @BeforeEach
    void setUp() {
        playerDataCache = mock(PlayerDataCache.class);
        PlayerDiscoveryCache discoveryCache = new PlayerDiscoveryCacheImpl();
        EventBus eventBus = new EventBus();
        eventListener = new RecordingDiscoveryListener();
        eventBus.register(eventListener);
        service = new ExplorationServiceImpl(playerDataCache, discoveryCache, new GreenrobotDomainEventPublisher(eventBus));
    }

    @Test
    void discover_ShouldMarkPlayerDirtyAndPublishEventForNewStructure() {
        // Act
        boolean discovered = service.discover(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        // Assert
        assertThat(discovered)
                .as("first encounter should be reported as new discovery")
                .isTrue();
        verify(playerDataCache).markDirty(PLAYER_ID);
        assertThat(eventListener.events)
                .as("new discovery should publish one event")
                .singleElement()
                .satisfies(event -> {
                    assertThat(event.getPlayer()).isEqualTo(PLAYER_ID);
                    assertThat(event.getWorld()).isEqualTo(WORLD_ID);
                    assertThat(event.getType()).isEqualTo(StructureType.ANCIENT_CITY);
                    assertThat(event.getStructureKey()).isEqualTo(STRUCTURE_KEY);
                });
    }

    @Test
    void discover_ShouldDoNothingForAlreadyDiscoveredStructure() {
        // Arrange
        service.discover(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        // Act
        boolean discoveredAgain = service.discover(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        // Assert
        assertThat(discoveredAgain)
                .as("repeated encounter should not count as new discovery")
                .isFalse();
        verify(playerDataCache, times(1)).markDirty(PLAYER_ID);
        assertThat(eventListener.events)
                .as("same structure should publish at most one event")
                .hasSize(1);
    }

    @Test
    void discover_ShouldTreatSameStructureKeyInAnotherWorldAsNew() {
        // Arrange
        service.discover(PLAYER_ID, WORLD_ID, ANCIENT_CITY);

        // Act
        boolean discoveredInOtherWorld = service.discover(
                PLAYER_ID,
                OTHER_WORLD_ID,
                ANCIENT_CITY
        );

        // Assert
        assertThat(discoveredInOtherWorld)
                .as("structure identity should be scoped by world")
                .isTrue();
        verify(playerDataCache, times(2)).markDirty(PLAYER_ID);
        assertThat(eventListener.events)
                .as("each world should produce its own discovery event")
                .hasSize(2);
    }

    public static final class RecordingDiscoveryListener {

        private final List<StructureDiscoveredEvent> events = new ArrayList<>();

        @Subscribe
        public void onStructureDiscovered(StructureDiscoveredEvent event) {
            events.add(event);
        }
    }
}
