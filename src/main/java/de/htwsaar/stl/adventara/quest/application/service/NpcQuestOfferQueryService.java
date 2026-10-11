package de.htwsaar.stl.adventara.quest.application.service;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerQuestScopeQuery;
import de.htwsaar.stl.adventara.dialogue.application.port.DialogueDefinitionSource;
import de.htwsaar.stl.adventara.dialogue.domain.model.Dialogue;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.domain.service.DialogueService;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOffer;
import de.htwsaar.stl.adventara.quest.application.model.NpcQuestOfferAction;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestOfferQuery;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.service.QuestRequirementEvaluator;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.NpcQuestDirectory;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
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
    private final DialogueService dialogueService;
    private final DialogueDefinitionSource dialogueRepository;
    private final QuestRequirementEvaluator requirementEvaluator =
            new QuestRequirementEvaluator();

    /**
     * Creates the query from quest definitions, player scope, and existing dialogue rules.
     *
     * @param questCatalog source of current quest definitions and their requirements
     * @param npcQuests source of NPC quest candidates
     * @param questScopeService source of quest identifiers visible to the player
     * @param dialogueService shared player dialogue selection and state snapshot rules
     * @param dialogueRepository source of NPC dialogue candidates for fallback detection
     */
    public NpcQuestOfferQueryService(
            QuestCatalogQuery questCatalog,
            NpcQuestDirectory npcQuests,
            PlayerQuestScopeQuery questScopeService,
            DialogueService dialogueService,
            DialogueDefinitionSource dialogueRepository
    ) {
        this.questCatalog = Objects.requireNonNull(questCatalog);
        this.npcQuests = Objects.requireNonNull(npcQuests);
        this.questScopeService = Objects.requireNonNull(questScopeService);
        this.dialogueService = Objects.requireNonNull(dialogueService);
        this.dialogueRepository = Objects.requireNonNull(dialogueRepository);
    }

    @Override
    public List<NpcQuestOffer> findOffers(UUID playerId, String npcId) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(npcId, "npcId");

        ConditionContext playerState = dialogueService.snapshot(playerId);
        Set<String> visibleQuestIds = questScopeService.getCurrentQuestNames(playerId);
        boolean npcMenuFallbackReachable = !hasSelectedDialogue(playerState, npcId);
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

            String questId = quest.id();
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
                if (npcMenuFallbackReachable && requirementEvaluator.areMet(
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
                if (npcMenuFallbackReachable) {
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

    private boolean hasSelectedDialogue(ConditionContext playerState, String npcId) {
        // The same captured progress drives selection and requirement evaluation in this query.
        List<Dialogue> candidates = dialogueRepository.findByNpcId(npcId);
        return dialogueService.getPlayerDialogue(playerState, candidates).isPresent();
    }

    private Set<String> completedQuestIds(ConditionContext playerState) {
        // Missing status entries are intentionally excluded rather than treated as locked quests.
        return playerState.questStatuses().entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Limits ordinary NPC offers to configured default quests in the current player scope. */
    private boolean isVisibleDefaultQuest(Quest quest, Set<String> visibleQuestIds) {
        return quest != null
                && quest.id() != null
                && visibleQuestIds.contains(quest.id())
                && quest.method() == Availability.DEFAULT;
    }
}
