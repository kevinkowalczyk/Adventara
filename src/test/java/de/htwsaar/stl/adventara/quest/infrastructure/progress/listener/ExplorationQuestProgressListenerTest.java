package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import static org.mockito.Mockito.*;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExplorationQuestProgressListenerTest {

    private static final UUID PLAYER_ID = UUID.fromString("db08b70d-e6bd-492a-9844-e8027feaca04");
    private static final UUID WORLD_ID = UUID.fromString("22c849cb-a820-428d-adc4-a9c9935ea2b7");
    private static final long STRUCTURE_KEY = 42L;

    private EventBus eventBus;
    private QuestProgressService progressService;
    private ExplorationQuestProgressListener listener;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        progressService = mock(QuestProgressService.class);
        listener = new ExplorationQuestProgressListener(
                progressService,
                eventBus
        );
        listener.init();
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
        verify(progressService).handleStructureDiscovery(PLAYER_ID, StructureType.ANCIENT_CITY);
    }

    @Test
    void destroy_ShouldStopReceivingDiscoveryEvents() {
        // Arrange
        listener.destroy();

        // Act
        eventBus.post(new StructureDiscoveredEvent(
                PLAYER_ID,
                WORLD_ID,
                StructureType.VILLAGE,
                STRUCTURE_KEY
        ));

        // Assert
        verifyNoMoreInteractions(progressService);
    }
}
