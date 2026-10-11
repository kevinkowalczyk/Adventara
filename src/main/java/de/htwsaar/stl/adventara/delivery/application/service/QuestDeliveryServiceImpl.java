package de.htwsaar.stl.adventara.delivery.application.service;

import de.htwsaar.stl.adventara.delivery.application.port.PlayerItemGateway;
import de.htwsaar.stl.adventara.delivery.application.port.inbound.QuestDeliveryService;
import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.delivery.domain.RemovalResult;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressRecorder;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestDeliveryServiceImpl implements QuestDeliveryService {

    private final QuestProgressQuery progressQuery;
    private final QuestProgressRecorder progressRecorder;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final PlayerItemGateway itemGateway;

    @Override
    public DeliveryResult deliver(
            UUID playerId,
            String npcId,
            String questKey,
            String objectiveKey
    ) {

        if (!statusQuery.isActive(playerId, questKey)) {
            return DeliveryResult.QUEST_NOT_ACTIVE;
        }

        Optional<Quest> definition = questCatalog.getQuest(questKey);

        if (definition.isEmpty()) {
            return DeliveryResult.QUEST_NOT_FOUND;
        }

        Quest quest = definition.get();

        Objective objective = quest.getObjectives()
                .stream()
                .filter(obj -> obj.getKey().equals(objectiveKey))
                .findFirst()
                .orElse(null);

        if (!(objective instanceof DeliveryObjective delivery)) {
            return DeliveryResult.OBJECTIVE_NOT_FOUND;
        }

        if (!delivery.npc().equals(npcId)) {
            return DeliveryResult.WRONG_NPC;
        }

        if (!progressQuery.progressOf(playerId, questKey).containsKey(objectiveKey)) {
            return DeliveryResult.QUEST_NOT_ACTIVE;
        }

        int current = progressQuery.currentProgress(playerId, questKey, objectiveKey);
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

        progressRecorder.addDeliveryProgress(playerId, questKey, objectiveKey, toDeliver);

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
