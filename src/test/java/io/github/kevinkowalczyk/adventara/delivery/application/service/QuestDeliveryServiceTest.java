package io.github.kevinkowalczyk.adventara.delivery.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestDeliveryServiceTest {

    private static final NpcId NPC = NpcId.of("village_warden");
    private static final QuestId QUEST = QuestId.of("supplies_for_the_watch");
    private static final ObjectiveKey OBJECTIVE = ObjectiveKey.of("deliver_logs");
    private static final ItemKey ITEM = ItemKey.parse("oak_log");
    private static final int REQUIRED = 16;
    private static final int FIRST_DELIVERY = 4;
    private static final int REMAINING = REQUIRED - FIRST_DELIVERY;

    @Mock private QuestProgressQuery progressQuery;
    @Mock private QuestProgressRecorder progressRecorder;
    @Mock private QuestStatusQuery statusService;
    @Mock private QuestCatalogQuery questService;
    @Mock private PlayerItemGateway itemGateway;
    @InjectMocks private QuestDeliveryService deliveryService;

    @Nested
    class Success {

        @Test
        void acceptsPartialDeliveryAndOnlyTakesRemainingOnNextVisit() {
            // Arrange
            UUID player = UUID.randomUUID();
            givenActiveDelivery(player);
            when(progressQuery.currentProgress(player, QUEST, OBJECTIVE)).thenReturn(0, FIRST_DELIVERY);
            when(itemGateway.count(player, ITEM)).thenReturn(FIRST_DELIVERY, REQUIRED);
            when(itemGateway.remove(player, ITEM, FIRST_DELIVERY)).thenReturn(RemovalResult.REMOVED);
            when(itemGateway.remove(player, ITEM, REMAINING)).thenReturn(RemovalResult.REMOVED);

            // Act
            var firstVisit = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);
            var secondVisit = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(firstVisit).isEqualTo(SUCCESS);
            assertThat(secondVisit).isEqualTo(SUCCESS);
            verify(itemGateway).remove(player, ITEM, FIRST_DELIVERY);
            verify(itemGateway).remove(player, ITEM, REMAINING);
            verify(progressRecorder).addDeliveryProgress(player, QUEST, OBJECTIVE, FIRST_DELIVERY);
            verify(progressRecorder).addDeliveryProgress(player, QUEST, OBJECTIVE, REMAINING);
        }

        @Test
        void selectsTheRequestedObjectiveAmongSeveral() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            ObjectiveKey secondObjective = ObjectiveKey.of("deliver_stone");
            ItemKey stone = ItemKey.parse("stone");
            Quest singleDelivery = quest();
            Quest quest = singleDelivery.toBuilder()
                    .objectives(List.of(
                            singleDelivery.objectives().getFirst(),
                            new DeliveryObjective(secondObjective, "Deliver stone", NPC, "stone", REQUIRED)))
                    .build();
            when(statusService.isActive(playerId, QUEST)).thenReturn(true);
            when(questService.getQuest(QUEST)).thenReturn(Optional.of(quest));
            when(progressQuery.progressOf(playerId, QUEST)).thenReturn(Map.of(OBJECTIVE, 0, secondObjective, 0));
            when(itemGateway.count(playerId, stone)).thenReturn(FIRST_DELIVERY);
            when(itemGateway.remove(playerId, stone, FIRST_DELIVERY)).thenReturn(RemovalResult.REMOVED);

            // Act
            var result = deliveryService.deliver(playerId, NPC, QUEST, secondObjective);

            // Assert
            assertThat(result).as("the requested delivery objective should succeed").isEqualTo(SUCCESS);
            verify(itemGateway).remove(playerId, stone, FIRST_DELIVERY);
            verify(itemGateway, never()).remove(eq(playerId), eq(ITEM), anyInt());
            verify(progressRecorder).addDeliveryProgress(playerId, QUEST, secondObjective, FIRST_DELIVERY);
        }
    }

    @Nested
    class ItemsNotTaken {

        @Test
        void whenTheInventoryIsEmpty() {
            // Arrange
            UUID player = UUID.randomUUID();
            givenActiveDelivery(player);
            when(itemGateway.count(player, ITEM)).thenReturn(0);

            // Act
            var result = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).isEqualTo(NOT_ENOUGH_ITEMS);
            verify(itemGateway, never()).remove(any(), any(), anyInt());
            verify(progressRecorder, never()).addDeliveryProgress(any(), any(), any(), anyInt());
        }

        @Test
        void withoutAProgressTracker() {
            // Arrange
            UUID player = UUID.randomUUID();
            when(statusService.isActive(player, QUEST)).thenReturn(true);
            when(questService.getQuest(QUEST)).thenReturn(Optional.of(quest()));
            when(progressQuery.progressOf(player, QUEST)).thenReturn(Map.of());

            // Act
            var result = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).isEqualTo(QUEST_NOT_ACTIVE);
            verifyNoInteractions(itemGateway);
        }

        @Test
        void whenTheTrackerLacksTheObjective() {
            // Arrange
            UUID player = UUID.randomUUID();
            givenActiveDelivery(player, Map.of());

            // Act
            var result = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).isEqualTo(QUEST_NOT_ACTIVE);
            verifyNoInteractions(itemGateway);
        }

        @Test
        void forACompletedObjective() {
            // Arrange
            UUID player = UUID.randomUUID();
            givenActiveDelivery(player);
            when(progressQuery.currentProgress(player, QUEST, OBJECTIVE)).thenReturn(REQUIRED);

            // Act
            var result = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).isEqualTo(ALREADY_COMPLETED);
            verifyNoInteractions(itemGateway);
        }
    }

    @Nested
    class FailedRemoval {

        @Test
        void doesNotRecordProgress() {
            // Arrange
            UUID player = UUID.randomUUID();
            givenActiveDelivery(player);
            when(itemGateway.count(player, ITEM)).thenReturn(FIRST_DELIVERY);
            when(itemGateway.remove(player, ITEM, FIRST_DELIVERY))
                    .thenReturn(RemovalResult.NOT_ENOUGH_ITEMS);

            // Act
            var result = deliveryService.deliver(player, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).isEqualTo(NOT_ENOUGH_ITEMS);
            verify(progressRecorder, never()).addDeliveryProgress(any(), any(), any(), anyInt());
        }

        @Test
        void reportsAnUnavailablePlayer() {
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
            verify(progressRecorder, never()).addDeliveryProgress(any(), any(), any(), anyInt());
        }
    }

    @Nested
    class Rejection {

        @Test
        void rejectsAnInactiveQuestBeforeLookingUpTheDefinition() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act
            var result = deliveryService.deliver(playerId, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).as("delivery requires an active quest")
                    .isEqualTo(QUEST_NOT_ACTIVE);
            verifyNoInteractions(questService, progressQuery, progressRecorder, itemGateway);
        }

        @Test
        void rejectsAMissingQuestDefinition() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            when(statusService.isActive(playerId, QUEST)).thenReturn(true);

            // Act
            var result = deliveryService.deliver(playerId, NPC, QUEST, OBJECTIVE);

            // Assert
            assertThat(result).as("delivery cannot continue without a quest definition")
                    .isEqualTo(QUEST_NOT_FOUND);
            verifyNoInteractions(progressQuery, progressRecorder, itemGateway);
        }

        @Test
        void rejectsAnUnknownObjective() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            givenActiveQuest(playerId);

            // Act
            var result = deliveryService.deliver(playerId, NPC, QUEST, ObjectiveKey.of("missing_objective"));

            // Assert
            assertThat(result).as("an unknown objective cannot receive deliveries")
                    .isEqualTo(OBJECTIVE_NOT_FOUND);
            verifyNoInteractions(progressQuery, progressRecorder, itemGateway);
        }

        @Test
        void rejectsAWrongNpc() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            givenActiveQuest(playerId);

            // Act
            var result = deliveryService.deliver(playerId, NpcId.of("other_npc"), QUEST, OBJECTIVE);

            // Assert
            assertThat(result).as("items must be delivered to the objective's NPC")
                    .isEqualTo(WRONG_NPC);
            verifyNoInteractions(progressQuery, progressRecorder, itemGateway);
        }
    }

    private void givenActiveQuest(UUID playerId) {
        when(statusService.isActive(playerId, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(Optional.of(quest()));
    }

    private void givenActiveDelivery(UUID player) {
        givenActiveDelivery(player, Map.of(OBJECTIVE, 0));
    }

    private void givenActiveDelivery(UUID player, Map<ObjectiveKey, Integer> progress) {
        when(statusService.isActive(player, QUEST)).thenReturn(true);
        when(questService.getQuest(QUEST)).thenReturn(Optional.of(quest()));
        when(progressQuery.progressOf(player, QUEST)).thenReturn(progress);
    }

    private Quest quest() {
        return Quest.builder()
                .id(QUEST)
                .objectives(List.of(new DeliveryObjective(
                        OBJECTIVE, "Deliver oak logs", NPC, "oak_log", REQUIRED)))
                .build();
    }
}
