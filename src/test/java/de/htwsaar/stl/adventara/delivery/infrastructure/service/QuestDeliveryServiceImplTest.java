package de.htwsaar.stl.adventara.delivery.infrastructure.service;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.delivery.domain.RemovalResult;
import de.htwsaar.stl.adventara.delivery.infrastructure.PlayerItemGateway;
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
