package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidance;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceAction;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceContact;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceObjective;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignGuidanceStep;
import io.github.kevinkowalczyk.adventara.campaign.application.model.GuidanceLocation;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignGuidanceQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueQuestOffer;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcDefinition;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerDataReadinessQuery;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOffer;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOfferAction;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.NpcQuestOfferQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Builds read-only next-step guidance for a player's tracked campaign. */
@Service
public class CampaignGuidanceQueryService implements CampaignGuidanceQuery {

    private final PlayerDataReadinessQuery readinessQuery;
    private final PlayerCampaignStateReader campaignStateReader;
    private final CampaignRepository campaignRepository;
    private final QuestCatalogQuery questCatalog;
    private final QuestStatusQuery questStatuses;
    private final QuestProgressQuery questProgress;
    private final NpcCatalogQuery npcCatalog;
    private final NpcQuestOfferQuery npcQuestOfferQuery;
    private final DialogueQuestOfferQuery dialogueQuestOfferQuery;

    /**
     * Creates a query service from the player's cached state and existing offer queries.
     *
     * @param readinessQuery source of the current player-data generation and readiness
     * @param campaignStateReader source of the player's tracked campaign and cached campaign status
     * @param campaignRepository source of configured campaign definitions and quest order
     * @param questCatalog source of loaded quest definitions
     * @param questStatusService source of cached quest statuses
     * @param questProgressService source of cached objective progress
     * @param npcCatalog source of loaded NPC definitions
     * @param npcQuestOfferQuery source of currently actionable normal NPC offers
     * @param dialogueQuestOfferQuery source of currently reachable dialogue offers
     */
    public CampaignGuidanceQueryService(
            PlayerDataReadinessQuery readinessQuery,
            PlayerCampaignStateReader campaignStateReader,
            CampaignRepository campaignRepository,
            QuestCatalogQuery questCatalog,
            QuestStatusQuery questStatuses,
            QuestProgressQuery questProgress,
            NpcCatalogQuery npcCatalog,
            NpcQuestOfferQuery npcQuestOfferQuery,
            DialogueQuestOfferQuery dialogueQuestOfferQuery
    ) {
        this.readinessQuery = Objects.requireNonNull(readinessQuery);
        this.campaignStateReader = Objects.requireNonNull(campaignStateReader);
        this.campaignRepository = Objects.requireNonNull(campaignRepository);
        this.questCatalog = Objects.requireNonNull(questCatalog);
        this.questStatuses = Objects.requireNonNull(questStatuses);
        this.questProgress = Objects.requireNonNull(questProgress);
        this.npcCatalog = Objects.requireNonNull(npcCatalog);
        this.npcQuestOfferQuery = Objects.requireNonNull(npcQuestOfferQuery);
        this.dialogueQuestOfferQuery = Objects.requireNonNull(dialogueQuestOfferQuery);
    }

    @Override
    public CampaignGuidance getGuidance(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        PlayerDataReadiness initialReadiness = readinessQuery.getReadiness(playerId);
        if (initialReadiness.state() != PlayerDataReadinessState.READY) {
            return readinessResult(initialReadiness);
        }

        CampaignGuidance guidance = calculateGuidance(playerId, initialReadiness.generation());
        PlayerDataReadiness currentReadiness = readinessQuery.getReadiness(playerId);
        if (currentReadiness.equals(initialReadiness)) {
            return guidance;
        }

        if (currentReadiness.state() == PlayerDataReadinessState.READY) {
            // A newly ready generation needs a fresh query before any of its data is shown.
            return new CampaignGuidance(
                    currentReadiness.generation(),
                    CampaignGuidanceState.LOADING,
                    Optional.empty(),
                    List.of()
            );
        }
        return readinessResult(currentReadiness);
    }

    /** Derives steps only from the tracked campaign and the captured cache-backed player state. */
    private CampaignGuidance calculateGuidance(UUID playerId, long generation) {
        Optional<CampaignId> trackedCampaignId = campaignStateReader.getTrackedCampaignId(playerId);
        if (trackedCampaignId.isEmpty()) {
            return new CampaignGuidance(generation, CampaignGuidanceState.NO_TRACKED_CAMPAIGN,
                    Optional.empty(), List.of());
        }

        CampaignId campaignId = trackedCampaignId.orElseThrow();
        Optional<CampaignStatus> campaignStatus = campaignStateReader
                .getCampaignStatus(playerId, campaignId);
        if (campaignStatus.orElse(null) != CampaignStatus.IN_PROGRESS
                || campaignRepository.findById(campaignId).isEmpty()) {
            return new CampaignGuidance(generation, CampaignGuidanceState.NO_STEPS,
                    Optional.of(campaignId), List.of());
        }

        List<QuestId> questIds = List.copyOf(
                new LinkedHashSet<>(campaignRepository.getQuestIds(campaignId))
        );
        Map<QuestId, QuestStatus> statuses = questStatuses.allFor(playerId).statuses();
        Map<QuestId, Quest> questsById = loadCampaignQuests(questIds);
        List<NpcDefinition> npcs = loadKnownNpcs();

        Map<QuestId, List<CampaignGuidanceStep>> offersByQuest = collectOffers(
                playerId, npcs, questsById, statuses
        );
        List<CampaignGuidanceStep> steps = new ArrayList<>();
        for (QuestId questId : questIds) {
            Quest quest = questsById.get(questId);
            QuestStatus status = statuses.get(questId);
            if (quest == null || status == null) {
                continue;
            }

            if (status == QuestStatus.READY) {
                steps.add(step(quest, CampaignGuidanceAction.CLAIM_REWARD, Optional.empty(),
                        List.of()));
            } else if (status == QuestStatus.ACTIVE) {
                steps.add(step(quest, CampaignGuidanceAction.TRACK_OBJECTIVES, Optional.empty(),
                        objectiveProgress(playerId, quest)));
            } else if (status == QuestStatus.UNLOCKED
                    && quest.method() == Availability.DEFAULT) {
                steps.add(step(quest, CampaignGuidanceAction.ACCEPT_FROM_JOURNAL, Optional.empty(),
                        List.of()));
            }

            steps.addAll(offersByQuest.getOrDefault(questId, List.of()));
        }

        steps.sort(stepComparator(questIds));
        CampaignGuidanceState resultState = steps.isEmpty()
                ? CampaignGuidanceState.NO_STEPS
                : CampaignGuidanceState.AVAILABLE;
        return new CampaignGuidance(generation, resultState, Optional.of(campaignId), steps);
    }

    /** Indexes loaded campaign quest definitions by their stable identifiers. */
    private Map<QuestId, Quest> loadCampaignQuests(List<QuestId> questIds) {
        Map<QuestId, Quest> quests = new HashMap<>();
        for (QuestId questId : questIds) {
            questCatalog.getQuest(questId)
                    .filter(quest -> questId.equals(quest.id()))
                    .ifPresent(quest -> quests.put(questId, quest));
        }
        return quests;
    }

    /** Deduplicates loaded NPC definitions and orders their IDs before any offer query runs. */
    private List<NpcDefinition> loadKnownNpcs() {
        Map<NpcId, NpcDefinition> definitionsById = new TreeMap<>();
        for (NpcDefinition npc : npcCatalog.all()) {
            if (npc != null) {
                definitionsById.putIfAbsent(npc.id(), npc);
            }
        }
        return List.copyOf(definitionsById.values());
    }

    /** Queries each known NPC once and limits all reported offers to the tracked campaign. */
    private Map<QuestId, List<CampaignGuidanceStep>> collectOffers(
            UUID playerId,
            List<NpcDefinition> npcs,
            Map<QuestId, Quest> questsById,
            Map<QuestId, QuestStatus> statuses
    ) {
        Map<QuestId, List<CampaignGuidanceStep>> offersByQuest = new LinkedHashMap<>();
        for (NpcDefinition npc : npcs) {
            CampaignGuidanceContact contact = npcContact(npc);
            for (NpcQuestOffer offer : npcQuestOfferQuery.findOffers(playerId, npc.id())) {
                addNormalNpcOffer(offersByQuest, offer, contact, questsById, statuses);
            }
            for (DialogueQuestOffer offer : dialogueQuestOfferQuery.findReachableOffers(
                    playerId, npc.id()
            )) {
                addDialogueOffer(offersByQuest, offer, contact, questsById, statuses);
            }
        }
        return offersByQuest;
    }

    /** Uses the configured NPC name verbatim, falling back to its ID when the name is absent. */
    private CampaignGuidanceContact npcContact(NpcDefinition npc) {
        return new CampaignGuidanceContact(
                npc.id(), npcCatalog.displayNameOf(npc.id()), npcLocation(npc));
    }

    /** Omits malformed configured positions rather than failing the complete guidance query. */
    private Optional<GuidanceLocation> npcLocation(NpcDefinition npc) {
        if (npc.world().isBlank()
                || !Double.isFinite(npc.x())
                || !Double.isFinite(npc.y())
                || !Double.isFinite(npc.z())) {
            return Optional.empty();
        }
        return Optional.of(new GuidanceLocation(npc.world(), npc.x(), npc.y(), npc.z()));
    }

    /** Keeps only the normal NPC action that matches the copied quest status. */
    private void addNormalNpcOffer(
            Map<QuestId, List<CampaignGuidanceStep>> offersByQuest,
            NpcQuestOffer offer,
            CampaignGuidanceContact contact,
            Map<QuestId, Quest> questsById,
            Map<QuestId, QuestStatus> statuses
    ) {
        Quest quest = questsById.get(offer.questId());
        QuestStatus status = statuses.get(offer.questId());
        if (!offer.npcId().equals(contact.npcId()) || quest == null
                || quest.method() != Availability.DEFAULT || status == null) {
            return;
        }

        CampaignGuidanceAction action;
        if (status == QuestStatus.LOCKED
                && offer.action() == NpcQuestOfferAction.UNLOCK_AT_NPC) {
            action = CampaignGuidanceAction.UNLOCK_AT_NPC;
        } else if (status == QuestStatus.UNLOCKED
                && offer.action() == NpcQuestOfferAction.ACCEPT_AT_NPC) {
            action = CampaignGuidanceAction.ACCEPT_AT_NPC;
        } else {
            // Journal acceptance is synthesized once for unlocked quests without an NPC contact.
            return;
        }
        addOffer(offersByQuest, step(quest, action, Optional.of(contact), List.of()));
    }

    /** Keeps reachable dialogue offers for both states accepted by the dialogue action. */
    private void addDialogueOffer(
            Map<QuestId, List<CampaignGuidanceStep>> offersByQuest,
            DialogueQuestOffer offer,
            CampaignGuidanceContact contact,
            Map<QuestId, Quest> questsById,
            Map<QuestId, QuestStatus> statuses
    ) {
        Quest quest = questsById.get(offer.questId());
        QuestStatus status = statuses.get(offer.questId());
        if (!offer.npcId().equals(contact.npcId()) || quest == null
                || (status != QuestStatus.LOCKED && status != QuestStatus.UNLOCKED)) {
            return;
        }
        addOffer(offersByQuest, step(quest, CampaignGuidanceAction.ACCEPT_IN_DIALOGUE,
                Optional.of(contact), List.of()));
    }

    /** Deduplicates the same quest and NPC action while retaining discovery order. */
    private void addOffer(
            Map<QuestId, List<CampaignGuidanceStep>> offersByQuest,
            CampaignGuidanceStep step
    ) {
        List<CampaignGuidanceStep> questOffers = offersByQuest.computeIfAbsent(
                step.questId(), ignored -> new ArrayList<>()
        );
        boolean duplicate = questOffers.stream().anyMatch(existing ->
                existing.action() == step.action()
                        && existing.contact().map(CampaignGuidanceContact::npcId)
                        .equals(step.contact().map(CampaignGuidanceContact::npcId))
        );
        if (!duplicate) {
            questOffers.add(step);
        }
    }

    /** Copies existing objective text and progress for one active quest. */
    private List<CampaignGuidanceObjective> objectiveProgress(UUID playerId, Quest quest) {
        Map<ObjectiveKey, Integer> progress = Map.copyOf(
                questProgress.progressOf(playerId, quest.id())
        );
        return quest.objectives().stream()
                .map(objective -> objectiveSnapshot(objective, progress))
                .toList();
    }

    /** Builds one objective value from its definition and copied progress map. */
    private CampaignGuidanceObjective objectiveSnapshot(
            Objective objective,
            Map<ObjectiveKey, Integer> progress
    ) {
        return new CampaignGuidanceObjective(
                objective.getKey(),
                objective.getTitle(),
                progress.getOrDefault(objective.getKey(), 0),
                objective.getAmount(),
                objectiveArea(objective)
        );
    }

    /** Copies an area's horizontal center into a guidance location; QuestArea has no Y value. */
    private Optional<GuidanceLocation> objectiveArea(Objective objective) {
        return switch (objective) {
            case EntityKillObjective kill -> kill.area().map(CampaignGuidanceQueryService::areaLocation);
            case VisitLocationObjective visit -> Optional.of(areaLocation(visit.area()));
            case BlockObjective ignored -> Optional.empty();
            case BlockTagObjective ignored -> Optional.empty();
            case EncounterObjective ignored -> Optional.empty();
            case StructureObjective ignored -> Optional.empty();
            case TalkToNpcObjective ignored -> Optional.empty();
            case DeliveryObjective ignored -> Optional.empty();
            case CraftItemObjective ignored -> Optional.empty();
        };
    }

    private static GuidanceLocation areaLocation(QuestArea area) {
        return new GuidanceLocation(area.worldName(), area.centerX(), 0, area.centerZ());
    }

    /** Copies the selected quest fields into an immutable guidance step. */
    private CampaignGuidanceStep step(
            Quest quest,
            CampaignGuidanceAction action,
            Optional<CampaignGuidanceContact> contact,
            List<CampaignGuidanceObjective> objectives
    ) {
        return new CampaignGuidanceStep(
                quest.id(), quest.name(), action, contact, objectives
        );
    }

    /** Sorts result steps by action class, campaign order, journal preference and NPC ID. */
    private Comparator<CampaignGuidanceStep> stepComparator(List<QuestId> questIds) {
        Map<QuestId, Integer> questOrder = new HashMap<>();
        for (int index = 0; index < questIds.size(); index++) {
            questOrder.putIfAbsent(questIds.get(index), index);
        }
        return Comparator.comparingInt((CampaignGuidanceStep step) -> priority(step.action()))
                .thenComparingInt(step -> questOrder.getOrDefault(
                        step.questId(), Integer.MAX_VALUE
                ))
                .thenComparingInt(step -> sameQuestPriority(step.action()))
                .thenComparing(step -> step.contact()
                        .map(contact -> contact.npcId().value())
                        .orElse(""))
                .thenComparingInt(step -> actionTieBreak(step.action()));
    }

    /** Assigns the cross-quest priority: reward, active objective, then new offer. */
    private int priority(CampaignGuidanceAction action) {
        return switch (action) {
            case CLAIM_REWARD -> 0;
            case TRACK_OBJECTIVES -> 1;
            default -> 2;
        };
    }

    /** Places journal actions before NPC actions for the same quest. */
    private int sameQuestPriority(CampaignGuidanceAction action) {
        return switch (action) {
            case ACCEPT_FROM_JOURNAL -> 0;
            case UNLOCK_AT_NPC, ACCEPT_AT_NPC, ACCEPT_IN_DIALOGUE -> 1;
            case CLAIM_REWARD, TRACK_OBJECTIVES -> 0;
        };
    }

    /** Resolves action ties for one contact without changing the preceding NPC-ID ordering. */
    private int actionTieBreak(CampaignGuidanceAction action) {
        return switch (action) {
            case UNLOCK_AT_NPC -> 0;
            case ACCEPT_AT_NPC -> 1;
            case ACCEPT_IN_DIALOGUE -> 2;
            case CLAIM_REWARD, TRACK_OBJECTIVES, ACCEPT_FROM_JOURNAL -> 0;
        };
    }

    /** Maps player-data gates to guidance result states without reading any other player data. */
    private CampaignGuidance readinessResult(PlayerDataReadiness readiness) {
        CampaignGuidanceState state = switch (readiness.state()) {
            case LOADING -> CampaignGuidanceState.LOADING;
            case FAILED -> CampaignGuidanceState.FAILED;
            case UNAVAILABLE -> CampaignGuidanceState.UNAVAILABLE;
            case READY -> throw new IllegalArgumentException("Ready data has no gate result");
        };
        return new CampaignGuidance(readiness.generation(), state, Optional.empty(), List.of());
    }
}
