package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.delivery.application.port.inbound.QuestDeliveryService;
import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.quest.domain.events.status.NpcInteractionEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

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
    private DomainEventPublisher eventPublisher;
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
        when(manager.get(PLAYER_ID)).thenReturn(Optional.of(menu));
        controller = new NpcQuestGuiController(
                eventPublisher,
                manager,
                service,
                trackerService,
                deliveryService,
                new TestPlatformTaskScheduler()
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
        verifyNoInteractions(eventPublisher, trackerService);
    }

    @Test
    void handleLeftClick_ShouldPublishInteractionForQuestAction() {
        // Arrange
        when(menu.isPageButton(QUEST_SLOT)).thenReturn(false);
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(menu.getActionForSlot(QUEST_SLOT))
                .thenReturn(Optional.of(new NpcMenuAction.QuestInteraction(QUEST_KEY)));

        // Act
        controller.handleLeftClick(PLAYER_ID, menu, QUEST_SLOT);

        // Assert
        ArgumentCaptor<NpcInteractionEvent> eventCaptor =
                ArgumentCaptor.forClass(NpcInteractionEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPlayer()).isEqualTo(PLAYER_ID);
        assertThat(eventCaptor.getValue().getQuestKey()).isEqualTo(QUEST_KEY);
        assertThat(eventCaptor.getValue().getNpcId()).isEqualTo(NPC_ID);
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
        when(deliveryService.deliver(PLAYER_ID, NPC_ID, QUEST_KEY, WOOD_OBJECTIVE))
                .thenReturn(DeliveryResult.SUCCESS);
        when(deliveryService.deliver(PLAYER_ID, NPC_ID, QUEST_KEY, STONE_OBJECTIVE))
                .thenReturn(DeliveryResult.NOT_ENOUGH_ITEMS);
        Player player = mock(Player.class);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);
            controller.handleLeftClick(PLAYER_ID, menu, QUEST_SLOT);
        }

        verify(deliveryService).deliver(PLAYER_ID, NPC_ID, QUEST_KEY, WOOD_OBJECTIVE);
        verify(deliveryService).deliver(PLAYER_ID, NPC_ID, QUEST_KEY, STONE_OBJECTIVE);
        ArgumentCaptor<Component> message = ArgumentCaptor.forClass(Component.class);
        verify(player).sendMessage(message.capture());
        assertThat(PlainTextComponentSerializer.plainText().serialize(message.getValue()))
                .contains("Items delivered", "You have no matching items to deliver");
        verifyNoInteractions(eventPublisher, trackerService);
    }

    @ParameterizedTest
    @EnumSource(DeliveryResult.class)
    void handleLeftClick_ShouldExplainEveryDeliveryResult(DeliveryResult result) {
        NpcMenuAction.ItemDelivery action = new NpcMenuAction.ItemDelivery(
                QUEST_KEY, List.of(WOOD_OBJECTIVE));
        when(menu.getActionForSlot(QUEST_SLOT)).thenReturn(Optional.of(action));
        when(menu.getNpcId()).thenReturn(NPC_ID);
        when(deliveryService.deliver(PLAYER_ID, NPC_ID, QUEST_KEY, WOOD_OBJECTIVE))
                .thenReturn(result);
        Player player = mock(Player.class);

        try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(() -> Bukkit.getPlayer(PLAYER_ID)).thenReturn(player);
            controller.handleLeftClick(PLAYER_ID, menu, QUEST_SLOT);
        }

        ArgumentCaptor<Component> message = ArgumentCaptor.forClass(Component.class);
        verify(player).sendMessage(message.capture());
        assertThat(PlainTextComponentSerializer.plainText().serialize(message.getValue()))
                .as("every delivery outcome needs an English player-facing message")
                .startsWith("Delivery: ")
                .doesNotContain(result.name());
    }
}
