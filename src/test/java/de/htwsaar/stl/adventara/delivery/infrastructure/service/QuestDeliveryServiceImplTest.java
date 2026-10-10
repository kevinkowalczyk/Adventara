package de.htwsaar.stl.adventara.delivery.infrastructure.service;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.delivery.domain.RemovalResult;
import de.htwsaar.stl.adventara.delivery.application.port.PlayerItemGateway;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static de.htwsaar.stl.adventara.delivery.domain.DeliveryResult.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestDeliveryServiceImplTest {

    private static final String NPC = "village_warden";
    private static final String QUEST = "supplies_for_the_watch";
    private static final String OBJECTIVE = "deliver_logs";
    private static final ItemKey ITEM = ItemKey.parse("oak_log");
    private static final int REQUIRED = 16;
    private static final int FIRST_DELIVERY = 4;
    private static final int REMAINING = REQUIRED - FIRST_DELIVERY;

    @Mock private QuestProgressService progressService;
    @Mock private QuestStatusService statusService;
    @Mock private QuestService questService;
    @Mock private PlayerItemGateway itemGateway;
    @Mock private QuestProgress tracker;
    @InjectMocks private QuestDeliveryServiceImpl deliveryService;

    @Test
    void deliver_ShouldAcceptPartialDeliveryAndOnlyTakeRemainingOnNextVisit() {
        UUID player = UUID.randomUUID();
        givenActiveDelivery(player);
        when(progressService.currentProgress(player, QUEST, OBJECTIVE)).thenReturn(0, FIRST_DELIVERY);
        when(itemGateway.count(player, ITEM)).thenReturn(FIRST_DELIVERY, REQUIRED);
        when(itemGateway.remove(player, ITEM, FIRST_DELIVERY)).thenReturn(RemovalResult.REMOVED);
        when(itemGateway.remove(player, ITEM, REMAINING)).thenReturn(RemovalResult.REMOVED);

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(SUCCESS);
        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(SUCCESS);

        verify(itemGateway).remove(player, ITEM, FIRST_DELIVERY);
        verify(itemGateway).remove(player, ITEM, REMAINING);
        verify(progressService).addObjectiveProgress(player, QUEST, OBJECTIVE, FIRST_DELIVERY);
        verify(progressService).addObjectiveProgress(player, QUEST, OBJECTIVE, REMAINING);
        verify(progressService, never()).completeObjective(player, QUEST, OBJECTIVE);
    }

    @Test
    void deliver_ShouldNotRemoveItemsWhenInventoryIsEmpty() {
        UUID player = UUID.randomUUID();
        givenActiveDelivery(player);
        when(itemGateway.count(player, ITEM)).thenReturn(0);

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(NOT_ENOUGH_ITEMS);

        verify(itemGateway, never()).remove(any(), any(), anyInt());
        verify(progressService, never()).addObjectiveProgress(any(), any(), any(), anyInt());
    }

    @Test
    void deliver_ShouldNotRemoveItemsWithoutProgressTracker() {
        UUID player = UUID.randomUUID();
        when(statusService.isActive(player, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(quest());
        when(progressService.getTracker(player, QUEST)).thenReturn(Optional.empty());

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(QUEST_NOT_ACTIVE);

        verifyNoInteractions(itemGateway);
    }

    @Test
    void deliver_ShouldNotRemoveItemsWhenTrackerLacksObjective() {
        UUID player = UUID.randomUUID();
        givenActiveDelivery(player, Map.of());

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(QUEST_NOT_ACTIVE);

        verifyNoInteractions(itemGateway);
    }

    @Test
    void deliver_ShouldNotRecordProgressWhenRemovalFails() {
        UUID player = UUID.randomUUID();
        givenActiveDelivery(player);
        when(itemGateway.count(player, ITEM)).thenReturn(FIRST_DELIVERY);
        when(itemGateway.remove(player, ITEM, FIRST_DELIVERY))
                .thenReturn(RemovalResult.NOT_ENOUGH_ITEMS);

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(NOT_ENOUGH_ITEMS);

        verify(progressService, never()).addObjectiveProgress(any(), any(), any(), anyInt());
    }

    @Test
    void deliver_ShouldNotRemoveItemsForCompletedObjective() {
        UUID player = UUID.randomUUID();
        givenActiveDelivery(player);
        when(progressService.currentProgress(player, QUEST, OBJECTIVE)).thenReturn(REQUIRED);

        assertThat(deliveryService.deliver(player, NPC, QUEST, OBJECTIVE)).isEqualTo(ALREADY_COMPLETED);

        verifyNoInteractions(itemGateway);
    }

    @Test
    void deliver_ShouldSelectRequestedObjectiveAmongSeveral() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String secondObjective = "deliver_stone";
        ItemKey stone = ItemKey.parse("stone");
        Quest quest = quest();
        quest.setObjectives(List.of(
                quest.getObjectives().getFirst(),
                new DeliveryObjective(secondObjective, "Deliver stone", NPC, "stone", REQUIRED)
        ));
        when(statusService.isActive(playerId, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(quest);
        when(progressService.getTracker(playerId, QUEST)).thenReturn(Optional.of(tracker));
        when(tracker.asMap()).thenReturn(Map.of(OBJECTIVE, 0, secondObjective, 0));
        when(itemGateway.count(playerId, stone)).thenReturn(FIRST_DELIVERY);
        when(itemGateway.remove(playerId, stone, FIRST_DELIVERY)).thenReturn(RemovalResult.REMOVED);

        // Act
        var result = deliveryService.deliver(playerId, NPC, QUEST, secondObjective);

        // Assert
        assertThat(result).as("the requested delivery objective should succeed").isEqualTo(SUCCESS);
        verify(itemGateway).remove(playerId, stone, FIRST_DELIVERY);
        verify(itemGateway, never()).remove(eq(playerId), eq(ITEM), anyInt());
        verify(progressService).addObjectiveProgress(playerId, QUEST, secondObjective, FIRST_DELIVERY);
    }

    @Test
    void deliver_ShouldRejectInactiveQuestBeforeLookingUpDefinition() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        var result = deliveryService.deliver(playerId, NPC, QUEST, OBJECTIVE);

        // Assert
        assertThat(result).as("delivery requires an active quest")
                .isEqualTo(QUEST_NOT_ACTIVE);
        verifyNoInteractions(questService, progressService, itemGateway);
    }

    @Test
    void deliver_ShouldRejectMissingQuestDefinition() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(statusService.isActive(playerId, QUEST)).thenReturn(true);

        // Act
        var result = deliveryService.deliver(playerId, NPC, QUEST, OBJECTIVE);

        // Assert
        assertThat(result).as("delivery cannot continue without a quest definition")
                .isEqualTo(QUEST_NOT_FOUND);
        verifyNoInteractions(progressService, itemGateway);
    }

    @Test
    void deliver_ShouldRejectUnknownObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenActiveQuest(playerId);

        // Act
        var result = deliveryService.deliver(playerId, NPC, QUEST, "missing_objective");

        // Assert
        assertThat(result).as("an unknown objective cannot receive deliveries")
                .isEqualTo(OBJECTIVE_NOT_FOUND);
        verifyNoInteractions(progressService, itemGateway);
    }

    @Test
    void deliver_ShouldRejectWrongNpc() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenActiveQuest(playerId);

        // Act
        var result = deliveryService.deliver(playerId, "other_npc", QUEST, OBJECTIVE);

        // Assert
        assertThat(result).as("items must be delivered to the objective's NPC")
                .isEqualTo(WRONG_NPC);
        verifyNoInteractions(progressService, itemGateway);
    }

    @Test
    void deliver_ShouldReportUnavailablePlayerWhenInventoryRemovalFails() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenActiveDelivery(playerId);
        when(itemGateway.count(playerId, ITEM)).thenReturn(FIRST_DELIVERY);
        when(itemGateway.remove(playerId, ITEM, FIRST_DELIVERY))
                .thenReturn(RemovalResult.PLAYER_NOT_AVAILABLE);

        // Act
        var result = deliveryService.deliver(playerId, NPC, QUEST, OBJECTIVE);

        // Assert
        assertThat(result).as("an unavailable player should be reported to the caller")
                .isEqualTo(PLAYER_NOT_AVAILABLE);
        verify(progressService, never()).addObjectiveProgress(any(), any(), any(), anyInt());
    }

    private void givenActiveQuest(UUID playerId) {
        when(statusService.isActive(playerId, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(quest());
    }

    private void givenActiveDelivery(UUID player) {
        givenActiveDelivery(player, Map.of(OBJECTIVE, 0));
    }

    private void givenActiveDelivery(UUID player, Map<String, Integer> progress) {
        when(statusService.isActive(player, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(quest());
        when(progressService.getTracker(player, QUEST)).thenReturn(Optional.of(tracker));
        when(tracker.asMap()).thenReturn(progress);
    }

    private Quest quest() {
        Quest quest = new Quest();
        quest.setId(QUEST);
        quest.setObjectives(List.of(new DeliveryObjective(
                OBJECTIVE, "Deliver oak logs", NPC, "oak_log", REQUIRED)));
        return quest;
    }
}
