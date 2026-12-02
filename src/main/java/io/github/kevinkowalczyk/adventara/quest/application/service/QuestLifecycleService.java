package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.application.port.CampaignQuestPlayability;
import io.github.kevinkowalczyk.adventara.quest.application.port.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.RequirementContextSource;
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
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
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
    public void interact(UUID player, String questKey) {
        statusStore.get(player, questKey)
                .flatMap(QuestTransitions::interactionTarget)
                .ifPresent(target -> {
                    switch (target) {
                        case ACTIVE -> activate(player, questKey);
                        case COMPLETED -> complete(player, questKey);
                        default -> throw new IllegalStateException("Unexpected interaction target " + target);
                    }
                });
    }

    @Override
    public void interactAtNpc(UUID player, String questKey, String npcId) {
        Optional<QuestStatus> current = statusStore.get(player, questKey);

        if (current.isEmpty()) {
            return;
        }

        if (current.get() == QuestStatus.LOCKED) {
            unlockAtNpc(player, questKey, npcId);
        } else {
            interact(player, questKey);
        }
    }

    @Override
    public AcceptanceResult acceptFromDialogue(UUID player, String questKey) {
        Optional<QuestStatus> current = statusStore.get(player, questKey);

        if (current.isEmpty()) {
            return AcceptanceResult.QUEST_NOT_FOUND;
        }

        AcceptanceResult result = QuestTransitions.acceptance(current.get());

        if (result == AcceptanceResult.ACCEPTED) {
            if (current.get() == QuestStatus.LOCKED) {
                unlock(player, questKey);
            }
            activate(player, questKey);
        }

        return result;
    }

    @Override
    public void markReady(UUID player, String questKey) {
        if (!hasStatus(player, questKey, QuestStatus.ACTIVE)) {
            return;
        }

        statusWriter.write(player, questKey, QuestStatus.READY);
        progressService.stopTracking(player, questKey);
    }

    @Override
    public void unlockEligible(UUID player) {
        unlockEligible(player, campaignPlayability.playableQuestKeys(player));
    }

    @Override
    public void unlockEligible(UUID player, Collection<String> questKeys) {
        RequirementContext context = requirementContexts.forPlayer(player);
        Set<String> lockedQuests = statusStore.getAll(player).entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.LOCKED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());

        questKeys.stream()
                .distinct()
                .filter(lockedQuests::contains)
                .filter(questKey -> catalog.getQuest(questKey)
                        .filter(quest -> quest.method() != Availability.DIALOGUE)
                        .filter(quest -> requirementsMet(quest, context))
                        .isPresent())
                .forEach(questKey -> unlock(player, questKey));
    }

    /** UNLOCKED -> ACTIVE; starts tracking objective progress. */
    private void activate(UUID player, String questKey) {
        if (!hasStatus(player, questKey, QuestStatus.UNLOCKED)) {
            return;
        }

        statusWriter.write(player, questKey, QuestStatus.ACTIVE);
        progressService.startTracking(player, questKey);
        eventPublisher.publish(new QuestActivatedEvent(player, questKey));
    }

    /**
     * READY -> COMPLETED for quests in the playable campaign scope. Completion grants rewards
     * synchronously through the completion event before dependent quests are unlocked.
     */
    private void complete(UUID player, String questKey) {
        if (!campaignPlayability.playableQuestKeys(player).contains(questKey)
                || !hasStatus(player, questKey, QuestStatus.READY)) {
            return;
        }

        statusWriter.write(player, questKey, QuestStatus.COMPLETED);
        eventPublisher.publish(new QuestCompletedEvent(player, questKey));
        unlockEligible(player);
    }

    /**
     * LOCKED -> UNLOCKED -> ACTIVE in one interaction when every requirement, including talking
     * to the NPC, is met. The unlock event precedes the activation event.
     */
    private void unlockAtNpc(UUID player, String questKey, String npcId) {
        RequirementContext context = requirementContexts.forNpcInteraction(player, npcId);

        // A status may outlive its definition after a reload; such quests stay locked.
        if (catalog.getQuest(questKey).filter(quest -> requirementsMet(quest, context)).isPresent()) {
            unlock(player, questKey);
            activate(player, questKey);
        }
    }

    /** LOCKED -> UNLOCKED without checking requirements. */
    private void unlock(UUID player, String questKey) {
        if (!hasStatus(player, questKey, QuestStatus.LOCKED)) {
            return;
        }

        statusWriter.write(player, questKey, QuestStatus.UNLOCKED);
        eventPublisher.publish(new QuestUnlockedEvent(player, questKey));
    }

    private boolean requirementsMet(Quest quest, RequirementContext context) {
        return requirementEvaluator.areMet(quest.requirements(), context);
    }

    private boolean hasStatus(UUID player, String questKey, QuestStatus status) {
        return statusStore.get(player, questKey).filter(status::equals).isPresent();
    }
}
