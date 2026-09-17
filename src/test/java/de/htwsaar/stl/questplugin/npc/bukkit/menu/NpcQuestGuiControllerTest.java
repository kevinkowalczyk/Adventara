package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.minecraft.tracker.QuestTrackerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NpcQuestGuiControllerTest {

    private static final UUID PLAYER_ID = UUID.fromString("2759ff8a-648a-4b04-bc1a-77163304b895");
    private static final int NEXT_PAGE_SLOT = 26;

    @Mock
    private EventBus eventBus;
    @Mock
    private NpcQuestGuiManager manager;
    @Mock
    private NpcQuestGuiService service;
    @Mock
    private QuestTrackerService trackerService;
    @Mock
    private NpcQuestGuiMenu menu;

    private NpcQuestGuiController controller;

    @BeforeEach
    void setUp() {
        controller = new NpcQuestGuiController(eventBus, manager, service, trackerService);
    }

    @Test
    void handleLeftClick_ShouldChangePageAndRenderWithoutInteractingWithQuest() {
        // Arrange
        when(menu.isPageButton(NEXT_PAGE_SLOT)).thenReturn(true);

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, NEXT_PAGE_SLOT);

        // Assert
        verify(menu).changePage(NEXT_PAGE_SLOT);
        verify(service).renderMenu(menu, PLAYER_ID);
        verifyNoInteractions(eventBus, trackerService);
    }
}
