package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.port.CampaignStateStore;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.service.CampaignRequirementEvaluator;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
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
public class CampaignLifecycleServiceImpl implements CampaignLifecycleService {

    private final CampaignStateStore store;
    private final CampaignRepository campaignRepository;
    private final QuestUnlockUseCase questUnlocks;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void interact(UUID playerId, String campaignId) {
        store.get(playerId, campaignId).ifPresent(status -> {
            if (status == CampaignStatus.AVAILABLE) {
                activateCampaign(playerId, campaignId);
            } else if (status == CampaignStatus.IN_PROGRESS) {
                selectCampaign(playerId, campaignId);
            }
        });
    }

    @Override
    public void selectCampaign(UUID playerId, String campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.IN_PROGRESS)) {
            return;
        }

        Optional<String> previousCampaign = store.getTrackedCampaign(playerId);
        if (previousCampaign.filter(campaignId::equals).isPresent()) {
            return;
        }

        store.setTrackedCampaign(playerId, campaignId);
        if (store.getTrackedCampaign(playerId).filter(campaignId::equals).isPresent()) {
            eventPublisher.publish(new CampaignTrackingChangedEvent(
                    playerId, previousCampaign, campaignId));
        }
    }

    @Override
    public void activateCampaign(UUID playerId, String campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.AVAILABLE)) {
            return;
        }

        store.put(playerId, campaignId, CampaignStatus.IN_PROGRESS);
        store.setTrackedCampaign(playerId, campaignId);
        eventPublisher.publish(new CampaignActivatedEvent(playerId, campaignId));
        questUnlocks.unlockEligible(playerId, campaignRepository.getQuestKeys(campaignId));
    }

    @Override
    public void completeCampaign(UUID playerId, String campaignId) {
        if (!hasStatus(playerId, campaignId, CampaignStatus.IN_PROGRESS)) {
            return;
        }

        store.put(playerId, campaignId, CampaignStatus.COMPLETED);
        store.getTrackedCampaign(playerId)
                .filter(campaignId::equals)
                .ifPresent(ignored -> store.clearTrackedCampaign(playerId));

        eventPublisher.publish(new CampaignCompletedEvent(playerId, campaignId));

        unlockEligibleCampaigns(playerId);
    }

    @Override
    public void completeCampaignForFinalQuest(UUID playerId, String questKey) {
        campaignRepository.findCampaignIdForQuest(questKey)
                .flatMap(campaignRepository::findById)
                .filter(campaign -> campaign.getCompletion() != null)
                .filter(campaign -> questKey.equals(campaign.getCompletion().getFinalQuest()))
                .ifPresent(campaign -> completeCampaign(playerId, campaign.getId()));
    }

    @Override
    public void unlockEligibleCampaigns(UUID playerId) {
        Map<String, CampaignStatus> statuses = store.getAll(playerId);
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

    private boolean hasStatus(UUID playerId, String campaignId, CampaignStatus status) {
        return store.get(playerId, campaignId).filter(status::equals).isPresent();
    }
}
