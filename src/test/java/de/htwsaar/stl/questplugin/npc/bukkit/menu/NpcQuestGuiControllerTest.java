package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.delivery.infrastructure.QuestDeliveryService;
import de.htwsaar.stl.questplugin.minecraft.tracker.QuestTrackerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NpcQuestGuiControllerTest {

    private static final UUID PLAYER_ID = UUID.fromString("2759ff8a-648a-4b04-bc1a-77163304b895");
    private static final int NEXT_PAGE_SLOT = 26;
    private static final int QUEST_SLOT = 0;
    private static final String NPC_ID = "farmer";
    private static final String QUEST_KEY = "supply_run";
    private static final String WOOD_OBJECTIVE = "deliver_wood";
    private static final String STONE_OBJECTIVE = "deliver_stone";

    @Mock
    private EventBus eventBus;
    @Mock
    private NpcQuestGuiManager manager;
    @Mock
    private NpcQuestGuiService service;
    @Mock
    private QuestTrackerService trackerService;
    @Mock
    private QuestDeliveryService deliveryService;
    @Mock
    private NpcQuestGuiMenu menu;

    private NpcQuestGuiController controller;

    @BeforeEach
    void setUp() {
        controller = new NpcQuestGuiController(
                eventBus,
                manager,
                service,
                trackerService,
                deliveryService
        );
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

    @Test
    void handleLeftClick_ShouldDeliverEveryObjectiveAssignedToSlot() {
        NpcMenuAction.ItemDelivery action = new NpcMenuAction.ItemDelivery(
                QUEST_KEY,
                List.of(WOOD_OBJECTIVE, STONE_OBJECTIVE)
        );
        when(menu.isPageButton(QUEST_SLOT)).thenReturn(false);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(menu.getActionForSlot(QUEST_SLOT)).thenReturn(Optional.of(action));

        controller.handleLeftClick(PLAYER_ID, menu, QUEST_SLOT);

        verify(deliveryService).deliver(PLAYER_ID, NPC_ID, QUEST_KEY, WOOD_OBJECTIVE);
        verify(deliveryService).deliver(PLAYER_ID, NPC_ID, QUEST_KEY, STONE_OBJECTIVE);
        verifyNoInteractions(eventBus, trackerService);
    }
}
