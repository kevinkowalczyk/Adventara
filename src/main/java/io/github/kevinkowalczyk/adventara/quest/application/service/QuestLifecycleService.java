package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CampaignQuestPlayability;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.service.QuestRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.Collection;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Moves quests through the transitions of {@link QuestLog}. Each successful transition marks the
 * player dirty, publishes the events the log recorded and keeps the progress tracker in sync. The
 * service decides when a transition is wanted: it checks requirements, the catalog and campaign
 * scope, which the log does not know about.
 */
@Service
public class QuestLifecycleService implements QuestInteractionUseCase, QuestUnlockUseCase,
        QuestReadinessUseCase {

    private final QuestCatalogQuery catalog;
    private final QuestLogRepository questLogs;
    private final QuestProgressService progressService;
    private final RequirementContextFactory requirementContexts;
    private final CampaignQuestPlayability campaignPlayability;
    private final DomainEventPublisher eventPublisher;
    private final QuestRequirementEvaluator requirementEvaluator = new QuestRequirementEvaluator();

    public QuestLifecycleService(
            QuestCatalogQuery catalog,
            QuestLogRepository questLogs,
            QuestProgressService progressService,
            RequirementContextSource requirementContextSource,
            CampaignQuestPlayability campaignPlayability,
            DomainEventPublisher eventPublisher
    ) {
        this.catalog = catalog;
        this.questLogs = questLogs;
        this.progressService = progressService;
        this.requirementContexts = new RequirementContextFactory(questLogs, requirementContextSource);
        this.campaignPlayability = campaignPlayability;
        this.eventPublisher = eventPublisher;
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

        if (result == AcceptanceResult.ACCEPTED) {
            // Dialogue may accept a locked quest without its requirements; unlock does nothing otherwise.
            unlock(player, questId);
            activate(player, questId);
        }

        return result;
    }

    @Override
    public void markReady(UUID player, QuestId questId) {
        questLogs.find(player).ifPresent(log -> {
            if (log.markReady(questId)) {
                commit(log);
                progressService.stopTracking(player, questId);
            }
        });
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

    /** UNLOCKED -> ACTIVE; starts tracking objective progress between the status and activation events. */
    private void activate(UUID player, QuestId questId) {
        questLogs.find(player).ifPresent(log -> {
            if (!log.activate(questId)) {
                return;
            }

            questLogs.changed(log);
            for (DomainEvent event : log.pullEvents()) {
                if (event instanceof QuestActivatedEvent) {
                    // Listeners of the activation already see the started progress.
                    progressService.startTracking(player, questId);
                }
                eventPublisher.publish(event);
            }
        });
    }

    /**
     * READY -> COMPLETED for quests in the playable campaign scope. Completion grants rewards
     * synchronously through the completion event before dependent quests are unlocked.
     */
    private void complete(UUID player, QuestId questId) {
        if (!campaignPlayability.playableQuestIds(player).contains(questId)) {
            return;
        }

        questLogs.find(player).ifPresent(log -> {
            if (log.complete(questId)) {
                commit(log);
                unlockEligible(player);
            }
        });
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
