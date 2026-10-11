package de.htwsaar.stl.adventara.quest.infrastructure.listener;

import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressRecorder;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExplorationQuestProgressListenerTest {

    private static final UUID PLAYER_ID = UUID.fromString("db08b70d-e6bd-492a-9844-e8027feaca04");
    private static final UUID WORLD_ID = UUID.fromString("22c849cb-a820-428d-adc4-a9c9935ea2b7");
    private static final long STRUCTURE_KEY = 42L;

    private EventBus eventBus;
    private QuestProgressRecorder progressRecorder;
    private ExplorationQuestProgressListener listener;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        progressRecorder = mock(QuestProgressRecorder.class);
        listener = new ExplorationQuestProgressListener(mock(DomainEventSubscriptions.class), progressRecorder);
        eventBus.register(listener);
    }

    @Test
    void structureDiscovered_ShouldForwardMappedTargetToProgressService() {
        // Act
        eventBus.post(new StructureDiscoveredEvent(
                PLAYER_ID,
                WORLD_ID,
                StructureType.ANCIENT_CITY,
                STRUCTURE_KEY
        ));

        // Assert
        verify(progressRecorder).onStructureDiscovery(PLAYER_ID, StructureType.ANCIENT_CITY);
    }

    @Test
    void destroy_ShouldStopReceivingDiscoveryEvents() {
        // Arrange
        eventBus.unregister(listener);

        // Act
        eventBus.post(new StructureDiscoveredEvent(
                PLAYER_ID,
                WORLD_ID,
                StructureType.VILLAGE,
                STRUCTURE_KEY
        ));

        // Assert
        verifyNoMoreInteractions(progressRecorder);
    }
}
