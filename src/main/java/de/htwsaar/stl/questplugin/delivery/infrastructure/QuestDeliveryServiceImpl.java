package de.htwsaar.stl.questplugin.delivery.infrastructure;

import de.htwsaar.stl.questplugin.delivery.domain.DeliveryResult;
import de.htwsaar.stl.questplugin.delivery.domain.ItemKey;
import de.htwsaar.stl.questplugin.delivery.domain.RemovalResult;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestDeliveryServiceImpl implements QuestDeliveryService {

    private final QuestProgressService progressService;
    private final QuestStatusService statusService;
    private final QuestService questService;
    private final PlayerItemGateway itemGateway;

    public DeliveryResult deliver(
            UUID playerId,
            String npcId,
            String questKey,
            String objectiveKey
    ) {

        if (!statusService.isActive(playerId, questKey)) {
            return DeliveryResult.QUEST_NOT_ACTIVE;
        }

        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            return DeliveryResult.QUEST_NOT_FOUND;
        }

        Objective objective = quest.getObjectives()
                .stream()
                .filter(obj -> obj.getKey().equals(objectiveKey))
                .findFirst()
                .orElse(null);

        if (objective == null) {
            return DeliveryResult.OBJECTIVE_NOT_FOUND;
        }

        if (!objective.getNpc().equals(npcId)) {
            return DeliveryResult.WRONG_NPC;
        }

        if (progressService.isCompleted(
                playerId,
                questKey,
                objectiveKey
        )) {
            return DeliveryResult.ALREADY_COMPLETED;
        }

        ItemKey key = ItemKey.parse(objective.getItem());

        RemovalResult removal = itemGateway.remove(
                playerId,
                key,
                objective.getAmount()
        );

        if (removal != RemovalResult.REMOVED) {
            return mapRemovalFailure(removal);
        }

        progressService.completeObjective(
                playerId,
                questKey,
                objectiveKey
        );

        return DeliveryResult.SUCCESS;
    }

    private DeliveryResult mapRemovalFailure(RemovalResult removal) {
        switch (removal) {
            case NOT_ENOUGH_ITEMS ->  {
                return DeliveryResult.NOT_ENOUGH_ITEMS;
            }

            case PLAYER_NOT_AVAILABLE -> {
                return DeliveryResult.PLAYER_NOT_AVAILABLE;
            }

            default ->  {
                return DeliveryResult.NOT_ENOUGH_ITEMS;
            }
        }
    }
}
