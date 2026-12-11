package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.CampaignQuestPlayability;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.QuestTransitions;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.service.QuestRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Moves quests through {@link QuestTransitions}. Every transition writes the new status, keeps the
 * progress tracker in sync and publishes the matching domain event.
 */
@Service
public class QuestLifecycleService implements QuestInteractionUseCase, QuestUnlockUseCase,
        QuestReadinessUseCase {

    private final QuestCatalogQuery catalog;
    private final QuestStatusStore statusStore;
    private final QuestStatusWriter statusWriter;
    private final QuestProgressService progressService;
    private final RequirementContextFactory requirementContexts;
    private final CampaignQuestPlayability campaignPlayability;
    private final DomainEventPublisher eventPublisher;
    private final QuestRequirementEvaluator requirementEvaluator = new QuestRequirementEvaluator();

    public QuestLifecycleService(
            QuestCatalogQuery catalog,
            QuestStatusStore statusStore,
            QuestStatusWriter statusWriter,
            QuestProgressService progressService,
            RequirementContextSource requirementContextSource,
            CampaignQuestPlayability campaignPlayability,
            DomainEventPublisher eventPublisher
    ) {
        this.catalog = catalog;
        this.statusStore = statusStore;
        this.statusWriter = statusWriter;
        this.progressService = progressService;
        this.requirementContexts = new RequirementContextFactory(statusStore, requirementContextSource);
        this.campaignPlayability = campaignPlayability;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public void interact(UUID player, QuestId questId) {
        statusStore.get(player, questId)
                .flatMap(QuestTransitions::interactionTarget)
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
        Optional<QuestStatus> current = statusStore.get(player, questId);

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
        Optional<QuestStatus> current = statusStore.get(player, questId);

        if (current.isEmpty()) {
            return AcceptanceResult.QUEST_NOT_FOUND;
        }

        AcceptanceResult result = QuestTransitions.acceptance(current.get());

        if (result == AcceptanceResult.ACCEPTED) {
            if (current.get() == QuestStatus.LOCKED) {
                unlock(player, questId);
            }
            activate(player, questId);
        }

        return result;
    }

    @Override
    public void markReady(UUID player, QuestId questId) {
        if (!hasStatus(player, questId, QuestStatus.ACTIVE)) {
            return;
        }

        statusWriter.write(player, questId, QuestStatus.READY);
        progressService.stopTracking(player, questId);
    }

    @Override
    public void unlockEligible(UUID player) {
        unlockEligible(player, campaignPlayability.playableQuestIds(player));
    }

    @Override
    public void unlockEligible(UUID player, Collection<QuestId> questIds) {
        RequirementContext context = requirementContexts.forPlayer(player);
        Set<QuestId> lockedQuests = statusStore.getAll(player).statuses().entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.LOCKED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());

        questIds.stream()
                .distinct()
                .filter(lockedQuests::contains)
                .filter(questId -> catalog.getQuest(questId)
                        .filter(quest -> quest.method() != Availability.DIALOGUE)
                        .filter(quest -> requirementsMet(quest, context))
                        .isPresent())
                .forEach(questId -> unlock(player, questId));
    }

    /** UNLOCKED -> ACTIVE; starts tracking objective progress. */
    private void activate(UUID player, QuestId questId) {
        if (!hasStatus(player, questId, QuestStatus.UNLOCKED)) {
            return;
        }

        statusWriter.write(player, questId, QuestStatus.ACTIVE);
        progressService.startTracking(player, questId);
        eventPublisher.publish(new QuestActivatedEvent(player, questId));
    }

    /**
     * READY -> COMPLETED for quests in the playable campaign scope. Completion grants rewards
     * synchronously through the completion event before dependent quests are unlocked.
     */
    private void complete(UUID player, QuestId questId) {
        if (!campaignPlayability.playableQuestIds(player).contains(questId)
                || !hasStatus(player, questId, QuestStatus.READY)) {
            return;
        }

        statusWriter.write(player, questId, QuestStatus.COMPLETED);
        eventPublisher.publish(new QuestCompletedEvent(player, questId));
        unlockEligible(player);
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
        if (!hasStatus(player, questId, QuestStatus.LOCKED)) {
            return;
        }

        statusWriter.write(player, questId, QuestStatus.UNLOCKED);
        eventPublisher.publish(new QuestUnlockedEvent(player, questId));
    }

    private boolean requirementsMet(Quest quest, RequirementContext context) {
        return requirementEvaluator.areMet(quest.requirements(), context);
    }

    private boolean hasStatus(UUID player, QuestId questId, QuestStatus status) {
        return statusStore.get(player, questId).filter(status::equals).isPresent();
    }
}
