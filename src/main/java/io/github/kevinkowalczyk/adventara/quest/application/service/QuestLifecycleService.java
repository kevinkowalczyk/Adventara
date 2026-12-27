package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.Requirement;
import java.util.List;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CampaignQuestPlayability;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.service.QuestRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.time.Clock;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Moves quests through the transitions of {@link QuestLog}. Each successful transition marks the
 * player dirty and publishes the events the log recorded, in order. The service decides when a
 * transition is wanted: it checks requirements, the catalog and campaign scope, which the log does
 * not know about. Readiness is not decided here: the log moves an active quest to ready when its
 * objective progress is complete.
 */
@Service
public class QuestLifecycleService implements QuestInteractionUseCase, QuestUnlockUseCase {

    private final QuestCatalogQuery catalog;
    private final QuestLogRepository questLogs;
    private final RequirementContextFactory requirementContexts;
    private final CampaignQuestPlayability campaignPlayability;
    private final DomainEventPublisher eventPublisher;
    private final Clock clock;
    private final QuestRequirementEvaluator requirementEvaluator = new QuestRequirementEvaluator();

    public QuestLifecycleService(
            QuestCatalogQuery catalog,
            QuestLogRepository questLogs,
            RequirementContextSource requirementContextSource,
            CampaignQuestPlayability campaignPlayability,
            DomainEventPublisher eventPublisher,
            Clock clock
    ) {
        this.catalog = catalog;
        this.questLogs = questLogs;
        this.requirementContexts = new RequirementContextFactory(questLogs, requirementContextSource);
        this.campaignPlayability = campaignPlayability;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    public void interact(UUID player, QuestId questId) {
        questLogs.find(player)
                .flatMap(log -> log.interactionTarget(questId))
                .ifPresent(target -> {
                    switch (target) {
                        case ACTIVE -> activate(player, questId);
                        case COMPLETED -> complete(player, questId);
                        default -> throw new IllegalStateException("Unexpected interaction target " + target);
                    }
                });
    }

    @Override
    public void interactAtNpc(UUID player, QuestId questId, NpcId npcId) {
        Optional<QuestStatus> current = statusOf(player, questId);

        if (current.isEmpty()) {
            return;
        }

        if (current.get() == QuestStatus.LOCKED) {
            unlockAtNpc(player, questId, npcId);
        } else {
            interact(player, questId);
        }
    }

    @Override
    public AcceptanceResult acceptFromDialogue(UUID player, QuestId questId) {
        AcceptanceResult result = questLogs.find(player)
                .map(log -> log.acceptance(questId))
                .orElse(AcceptanceResult.QUEST_NOT_FOUND);

        if (result != AcceptanceResult.ACCEPTED) {
            return result;
        }
        if (statusOf(player, questId).filter(QuestStatus.LOCKED::equals).isPresent()) {
            Optional<Quest> quest = catalog.getQuest(questId);
            // A status may outlive its definition after a reload; such quests stay locked.
            if (quest.isEmpty()) {
                return AcceptanceResult.QUEST_NOT_FOUND;
            }
            if (!requirementsMetInDialogue(player, quest.get())) {
                return AcceptanceResult.REQUIREMENTS_NOT_MET;
            }
            unlock(player, questId);
        }
        activate(player, questId);
        return result;
    }

    /** The conversation replaces the talk with the NPC of the quest; required quests and skills still count. */
    private boolean requirementsMetInDialogue(UUID player, Quest quest) {
        List<Requirement> requirements = quest.requirements().stream()
                .filter(requirement -> !(requirement instanceof TalkToNpcRequirement))
                .toList();
        return requirementEvaluator.areMet(requirements, requirementContexts.forPlayer(player));
    }

    @Override
    public void unlockEligible(UUID player) {
        unlockEligible(player, campaignPlayability.playableQuestIds(player));
    }

    @Override
    public void unlockEligible(UUID player, Collection<QuestId> questIds) {
        RequirementContext context = requirementContexts.forPlayer(player);
        Set<QuestId> lockedQuests = questLogs.find(player)
                .map(log -> log.questsWithStatus(QuestStatus.LOCKED))
                .orElseGet(Set::of);

        questIds.stream()
                .distinct()
                .filter(lockedQuests::contains)
                .filter(questId -> catalog.getQuest(questId)
                        .filter(quest -> quest.method() != Availability.DIALOGUE)
                        .filter(quest -> requirementsMet(quest, context))
                        .isPresent())
                .forEach(questId -> unlock(player, questId));
    }

    /** UNLOCKED -> ACTIVE. The log creates the objective progress of the quest with the transition. */
    private void activate(UUID player, QuestId questId) {
        questLogs.find(player).ifPresent(log -> catalog.getQuest(questId).ifPresent(quest -> {
            if (log.activate(quest)) {
                commit(log);
            }
        }));
    }

    /**
     * READY -> COMPLETED for quests in the playable campaign scope. The log creates the reward claims
     * with the transition; the completion event starts their delivery, which waits for a save and does
     * not hold up the unlock of dependent quests. A quest without a loaded definition stays ready, because its rewards are unknown.
     */
    private void complete(UUID player, QuestId questId) {
        if (!campaignPlayability.playableQuestIds(player).contains(questId)) {
            return;
        }

        questLogs.find(player).ifPresent(log -> catalog.getQuest(questId).ifPresent(quest -> {
            if (log.complete(quest, clock.instant())) {
                commit(log);
                unlockEligible(player);
            }
        }));
    }

    /**
     * LOCKED -> UNLOCKED -> ACTIVE in one interaction when every requirement, including talking
     * to the NPC, is met. The unlock event precedes the activation event.
     */
    private void unlockAtNpc(UUID player, QuestId questId, NpcId npcId) {
        RequirementContext context = requirementContexts.forNpcInteraction(player, npcId);

        // A status may outlive its definition after a reload; such quests stay locked.
        if (catalog.getQuest(questId).filter(quest -> requirementsMet(quest, context)).isPresent()) {
            unlock(player, questId);
            activate(player, questId);
        }
    }

    /** LOCKED -> UNLOCKED without checking requirements. */
    private void unlock(UUID player, QuestId questId) {
        questLogs.find(player).ifPresent(log -> {
            if (log.unlock(questId)) {
                commit(log);
            }
        });
    }

    /** Marks the player dirty, then publishes the events the log recorded, in order. */
    private void commit(QuestLog log) {
        questLogs.changed(log);
        log.pullEvents().forEach(eventPublisher::publish);
    }

    private boolean requirementsMet(Quest quest, RequirementContext context) {
        return requirementEvaluator.areMet(quest.requirements(), context);
    }

    private Optional<QuestStatus> statusOf(UUID player, QuestId questId) {
        return questLogs.find(player).flatMap(log -> log.statusOf(questId));
    }
}
