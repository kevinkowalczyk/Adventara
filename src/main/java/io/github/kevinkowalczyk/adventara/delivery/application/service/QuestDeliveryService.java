package io.github.kevinkowalczyk.adventara.delivery.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestDeliveryService implements QuestDeliveryUseCase {

    private final QuestProgressQuery progressQuery;
    private final QuestProgressRecorder progressRecorder;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final PlayerItemGateway itemGateway;

    @Override
    public DeliveryResult deliver(
            UUID playerId,
            NpcId npcId,
            QuestId questId,
            ObjectiveKey objectiveKey
    ) {

        if (!statusQuery.isActive(playerId, questId)) {
            return DeliveryResult.QUEST_NOT_ACTIVE;
        }

        Optional<Quest> definition = questCatalog.getQuest(questId);

        if (definition.isEmpty()) {
            return DeliveryResult.QUEST_NOT_FOUND;
        }

        Quest quest = definition.get();

        Objective objective = quest.objectives()
                .stream()
                .filter(obj -> obj.getKey().equals(objectiveKey))
                .findFirst()
                .orElse(null);

        if (!(objective instanceof DeliveryObjective delivery)) {
            return DeliveryResult.OBJECTIVE_NOT_FOUND;
        }

        if (!delivery.npcId().equals(npcId)) {
            return DeliveryResult.WRONG_NPC;
        }

        if (!progressQuery.progressOf(playerId, questId).containsKey(objectiveKey)) {
            return DeliveryResult.QUEST_NOT_ACTIVE;
        }

        int current = progressQuery.currentProgress(playerId, questId, objectiveKey);
        int remaining = delivery.amount() - current;

        if (remaining <= 0) {
            return DeliveryResult.ALREADY_COMPLETED;
        }

        ItemKey key = ItemKey.parse(delivery.item());

        int available = itemGateway.count(playerId, key);
        int toDeliver = Math.min(remaining, available);

        if (toDeliver <= 0) {
            return DeliveryResult.NOT_ENOUGH_ITEMS;
        }

        RemovalResult removal = itemGateway.remove(
                playerId,
                key,
                toDeliver
        );

        if (removal != RemovalResult.REMOVED) {
            return mapRemovalFailure(removal);
        }

        progressRecorder.addDeliveryProgress(playerId, questId, objectiveKey, toDeliver);

        return DeliveryResult.SUCCESS;
    }

    /** Converts an inventory rejection without updating the objective or retrying removal. */
    private DeliveryResult mapRemovalFailure(RemovalResult removal) {
        switch (removal) {
            case PLAYER_NOT_AVAILABLE -> {
                return DeliveryResult.PLAYER_NOT_AVAILABLE;
            }

            default ->  {
                return DeliveryResult.NOT_ENOUGH_ITEMS;
            }
        }
    }
}
