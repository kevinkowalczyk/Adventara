package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSelectionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueQuestMenuQuery;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOffer;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOfferAction;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.NpcQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.service.QuestRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.NpcQuestDirectory;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Coordinates read-only quest-offer guidance for normal NPC menus. */
@Service
public class NpcQuestOfferQueryService implements NpcQuestOfferQuery {

    private final QuestCatalogQuery questCatalog;
    private final NpcQuestDirectory npcQuests;
    private final PlayerQuestScopeQuery questScopeService;
    private final DialogueSelectionQuery dialogues;
    private final DialogueQuestMenuQuery dialogueQuestMenus;
    private final QuestRequirementEvaluator requirementEvaluator =
            new QuestRequirementEvaluator();

    /**
     * Creates the query from quest definitions, player scope, and existing dialogue rules.
     *
     * @param questCatalog source of current quest definitions and their requirements
     * @param npcQuests source of NPC quest candidates
     * @param questScopeService source of quest identifiers visible to the player
     * @param dialogues player state snapshot and dialogue selection of the dialogue feature
     * @param dialogueQuestMenus explicit quest-menu routes in the selected conversation
     */
    public NpcQuestOfferQueryService(
            QuestCatalogQuery questCatalog,
            NpcQuestDirectory npcQuests,
            PlayerQuestScopeQuery questScopeService,
            DialogueSelectionQuery dialogues,
            DialogueQuestMenuQuery dialogueQuestMenus
    ) {
        this.questCatalog = Objects.requireNonNull(questCatalog);
        this.npcQuests = Objects.requireNonNull(npcQuests);
        this.questScopeService = Objects.requireNonNull(questScopeService);
        this.dialogues = Objects.requireNonNull(dialogues);
        this.dialogueQuestMenus = Objects.requireNonNull(dialogueQuestMenus);
    }

    @Override
    public List<NpcQuestOffer> findOffers(UUID playerId, NpcId npcId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(npcId, "npcId");

        ConditionContext playerState = dialogues.snapshot(playerId);
        Collection<QuestId> visibleQuestIds = questScopeService.getCurrentQuestIds(playerId);
        boolean npcMenuReachable = !hasSelectedDialogue(playerState, npcId)
                || dialogueQuestMenus.isReachable(playerState, npcId);
        RequirementContext requirementContext = new RequirementContext(
                completedQuestIds(playerState),
                playerState.skills(),
                Optional.of(npcId)
        );

        Set<NpcQuestOffer> distinctOffers = new LinkedHashSet<>();
        for (Quest quest : npcQuests.offersFor(npcId)) {
            if (!isVisibleDefaultQuest(quest, visibleQuestIds)) {
                continue;
            }

            QuestId questId = quest.id();
            QuestStatus status = playerState.questStatuses().get(questId);
            if (status == null) {
                continue;
            }

            Optional<Quest> definition = questCatalog.getQuest(questId);
            if (definition.isEmpty()) {
                continue;
            }
            Quest currentQuest = definition.get();

            if (status == QuestStatus.LOCKED) {
                if (npcMenuReachable && requirementEvaluator.areMet(
                        currentQuest.requirements(), requirementContext)) {
                    distinctOffers.add(new NpcQuestOffer(
                            npcId,
                            questId,
                            NpcQuestOfferAction.UNLOCK_AT_NPC
                    ));
                }
                continue;
            }

            if (status == QuestStatus.UNLOCKED) {
                distinctOffers.add(new NpcQuestOffer(
                        npcId,
                        questId,
                        NpcQuestOfferAction.ACCEPT_FROM_JOURNAL
                ));
                if (npcMenuReachable) {
                    distinctOffers.add(new NpcQuestOffer(
                            npcId,
                            questId,
                            NpcQuestOfferAction.ACCEPT_AT_NPC
                    ));
                }
            }
        }

        return List.copyOf(distinctOffers);
    }

    private boolean hasSelectedDialogue(ConditionContext playerState, NpcId npcId) {
        // The same captured progress drives selection and requirement evaluation in this query.
        return dialogues.hasSelectedDialogue(playerState, npcId);
    }

    private Set<QuestId> completedQuestIds(ConditionContext playerState) {
        // Missing status entries are intentionally excluded rather than treated as locked quests.
        return playerState.questStatuses().entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Limits ordinary NPC offers to configured default quests in the current player scope. */
    private boolean isVisibleDefaultQuest(Quest quest, Collection<QuestId> visibleQuestIds) {
        return quest != null
                && quest.id() != null
                && visibleQuestIds.contains(quest.id())
                && quest.method() == Availability.DEFAULT;
    }
}
