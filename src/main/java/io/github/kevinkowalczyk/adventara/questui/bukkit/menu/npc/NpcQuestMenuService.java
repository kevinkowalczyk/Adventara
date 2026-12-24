package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.DeliveryReadinessQuery;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardModel;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardOrdering;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestView;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view.QuestViewAssembler;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.TrackedQuests;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Prepares the cards of one NPC's quest menu and performs its deliveries. Cards read the live
 * inventory for delivery readiness, so all methods must be called in the player's context.
 */
@Component
@RequiredArgsConstructor
public class NpcQuestMenuService {

    private final QuestViewAssembler viewAssembler;
    private final QuestStatusQuery statusQuery;
    private final QuestCatalogQuery questCatalog;
    private final NpcQuestDirectory npcQuests;
    private final PlayerQuestScopeQuery questScope;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignCatalogQuery campaignCatalog;
    private final DeliveryReadinessQuery deliveryReadiness;
    private final QuestDeliveryUseCase deliveries;

    /**
     * @param tracked quests on the player's sidebar, pinned or through the story
     * @return the NPC's offers and open deliveries inside the player's current scope, sorted
     */
    public List<QuestCard> cards(UUID player, NpcId npcId, TrackedQuests tracked) {
        return views(player, npcId).stream()
                .map(view -> new QuestCardOrdering.Entry(view, campaignCatalog.campaignOfQuest(view.quest().id())))
                .sorted(QuestCardOrdering.comparator(campaignState.getTrackedCampaignId(player)))
                .map(entry -> QuestCardModel.npcCard(entry.view(), entry.campaign(),
                        tracked.of(entry.view().quest().id()), this::questName, npcId,
                        carriedByObjective(player, entry.view(), npcId)))
                .toList();
    }

    /**
     * Delivers as much as possible for every open delivery objective of the quest at this NPC.
     *
     * @return the distinct outcomes in objective order; empty if nothing was open
     */
    public Set<DeliveryResult> deliver(UUID player, NpcId npcId, QuestId questId) {
        return views(player, npcId).stream()
                .filter(view -> view.quest().id().equals(questId))
                .flatMap(view -> QuestCardModel.deliveriesTo(view, npcId).stream())
                .map(objective -> deliveries.deliver(player, npcId, questId, objective.getKey()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public String questName(QuestId questId) {
        return questCatalog.getQuest(questId).map(Quest::name).orElse(questId.value());
    }

    /** Offers and active deliveries of the NPC that are in scope; dialogue offers once accepted. */
    List<QuestView> views(UUID player, NpcId npcId) {
        Map<QuestId, QuestStatus> statuses = statusQuery.allFor(player).statuses();
        Collection<QuestId> visibleQuests = questScope.getCurrentQuestIds(player);
        Collection<QuestId> dialogueQuests = questScope.getDialogueQuestIds(player);

        Map<QuestId, Quest> quests = new LinkedHashMap<>();
        npcQuests.offersFor(npcId).forEach(quest -> quests.put(quest.id(), quest));
        npcQuests.deliveriesFor(npcId).stream()
                .filter(quest -> {
                    QuestStatus status = statuses.getOrDefault(quest.id(), QuestStatus.LOCKED);
                    return status == QuestStatus.ACTIVE || status == QuestStatus.READY;
                })
                .forEach(quest -> quests.putIfAbsent(quest.id(), quest));

        List<Quest> visible = quests.values().stream()
                .filter(quest -> visibleQuests.contains(quest.id()))
                .filter(quest -> quest.method() != Availability.DIALOGUE || dialogueQuests.contains(quest.id()))
                .toList();
        return viewAssembler.assemble(player, visible, statuses, Optional.of(npcId));
    }

    private Map<ObjectiveKey, Integer> carriedByObjective(UUID player, QuestView view, NpcId npcId) {
        if (view.status() != QuestStatus.ACTIVE) {
            return Map.of();
        }
        return QuestCardModel.deliveriesTo(view, npcId).stream().collect(Collectors.toMap(
                DeliveryObjective::getKey,
                objective -> deliveryReadiness.carriedAmount(player, objective.item())));
    }
}
