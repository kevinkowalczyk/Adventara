package de.htwsaar.stl.questplugin.progress.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureType;
import de.htwsaar.stl.questplugin.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.questplugin.progress.mapper.ExplorationMapper;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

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
                new ExplorationMapper(),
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
        verify(progressService).handleProgress(PLAYER_ID, QuestTargetType.ANCIENT_CITY);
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
