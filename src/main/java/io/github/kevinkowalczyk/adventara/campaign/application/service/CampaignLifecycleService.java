package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCompletionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignInteractionUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUntrackingUseCase;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignUntrackedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Enforces campaign state transitions. A campaign can start only from {@code AVAILABLE};
 * multiple campaigns may be in progress while exactly one is tracked for presentation.
 * Completion is accepted only from {@code IN_PROGRESS}.
 */
@Service
@RequiredArgsConstructor
public class CampaignLifecycleService implements CampaignInteractionUseCase, CampaignCompletionUseCase,
        CampaignUnlockUseCase, CampaignUntrackingUseCase {

    private final CampaignStateStore store;
    private final CampaignRepository campaignRepository;
    private final QuestUnlockUseCase questUnlocks;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void interact(UUID playerId, CampaignId campaignId) {
        store.get(playerId, campaignId).ifPresent(status -> {
            if (status == CampaignStatus.AVAILABLE) {
                activateCampaign(playerId, campaignId);
            } else if (status == CampaignStatus.IN_PROGRESS) {
                selectCampaign(playerId, campaignId);
            }
        });
    }

    @Override
    public void untrack(UUID playerId, CampaignId campaignId) {
        store.getTrackedCampaignId(playerId)
                .filter(campaignId::equals)
                .ifPresent(ignored -> {
                    store.clearTrackedCampaign(playerId);
                    eventPublisher.publish(new CampaignUntrackedEvent(playerId, campaignId));
                });
    }

    /** Tracks an in-progress campaign without changing campaign states. */
    private void selectCampaign(UUID playerId, CampaignId campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.IN_PROGRESS)) {
            return;
        }

        Optional<CampaignId> previousCampaignId = store.getTrackedCampaignId(playerId);
        if (previousCampaignId.filter(campaignId::equals).isPresent()) {
            return;
        }

        store.setTrackedCampaign(playerId, campaignId);
        if (store.getTrackedCampaignId(playerId).filter(campaignId::equals).isPresent()) {
            eventPublisher.publish(new CampaignTrackingChangedEvent(
                    playerId, previousCampaignId, campaignId));
        }
    }

    /** AVAILABLE -> IN_PROGRESS; tracks it and publishes before unlocking its quests. */
    private void activateCampaign(UUID playerId, CampaignId campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.AVAILABLE)) {
            return;
        }

        store.put(playerId, campaignId, CampaignStatus.IN_PROGRESS);
        store.setTrackedCampaign(playerId, campaignId);
        eventPublisher.publish(new CampaignActivatedEvent(playerId, campaignId));
        questUnlocks.unlockEligible(playerId, campaignRepository.getQuestIds(campaignId));
    }

    /** IN_PROGRESS -> COMPLETED; clears own tracking, publishes, then unlocks dependents. */
    private void completeCampaign(UUID playerId, CampaignId campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.IN_PROGRESS)) {
            return;
        }

        store.put(playerId, campaignId, CampaignStatus.COMPLETED);
        store.getTrackedCampaignId(playerId)
                .filter(campaignId::equals)
                .ifPresent(ignored -> store.clearTrackedCampaign(playerId));

        eventPublisher.publish(new CampaignCompletedEvent(playerId, campaignId));

        unlockEligibleCampaigns(playerId);
    }

    @Override
    public void completeCampaignForFinalQuest(UUID playerId, QuestId questId) {
        campaignRepository.findCampaignIdForQuest(questId)
                .flatMap(campaignRepository::findById)
                .filter(campaign -> campaign.getCompletion() != null)
                .filter(campaign -> questId.equals(campaign.getCompletion().getFinalQuest()))
                .ifPresent(campaign -> completeCampaign(playerId, campaign.getId()));
    }

    @Override
    public void unlockEligibleCampaigns(UUID playerId) {
        Map<CampaignId, CampaignStatus> statuses = store.getAll(playerId).statuses();
        List<Campaign> lockedCampaigns = statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == CampaignStatus.LOCKED)
                .map(Map.Entry::getKey)
                .map(campaignRepository::findById)
                .flatMap(Optional::stream)
                .toList();

        lockedCampaigns.stream()
                .filter(campaign -> CampaignRequirementEvaluator.areMet(campaign, statuses))
                .forEach(campaign -> {
                    store.put(playerId, campaign.getId(), CampaignStatus.AVAILABLE);
                    eventPublisher.publish(new CampaignAvailableEvent(playerId, campaign.getId()));
                });
    }

    private boolean hasStatus(UUID playerId, CampaignId campaignId, CampaignStatus status) {
        return store.get(playerId, campaignId).filter(status::equals).isPresent();
    }
}
