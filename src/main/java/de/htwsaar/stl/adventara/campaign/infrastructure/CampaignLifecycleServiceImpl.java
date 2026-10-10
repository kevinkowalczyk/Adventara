package de.htwsaar.stl.adventara.campaign.infrastructure;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Enforces campaign state transitions. A campaign can start only from
 * {@code AVAILABLE}; multiple campaigns may be in progress while exactly one is
 * tracked for presentation. Completion is accepted only from {@code IN_PROGRESS}.
 * Relevant changes are published on the application event bus.
 */
@Service
@RequiredArgsConstructor
public class CampaignLifecycleServiceImpl implements CampaignLifecycleService {

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;
    private final QuestLifecycleService questLifecycleService;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void selectCampaign(UUID playerId, String campaignId) {
        boolean inProgress = campaignService.getCampaignStatus(playerId, campaignId)
                .map(status -> status == CampaignStatus.IN_PROGRESS)
                .orElse(false);
        if (!inProgress) {
            return;
        }

        Optional<String> previousCampaign = campaignService.getTrackedCampaign(playerId);
        if (previousCampaign.filter(campaignId::equals).isPresent()) {
            return;
        }

        campaignService.trackCampaign(playerId, campaignId);
        if (campaignService.getTrackedCampaign(playerId).filter(campaignId::equals).isPresent()) {
            eventPublisher.publish(new CampaignTrackingChangedEvent(
                    playerId, previousCampaign, campaignId));
        }
    }

    @Override
    public void activateCampaign(UUID playerId, String campaignId) {
        if (!isAvailable(playerId, campaignId)) {
            return;
        }

        startCampaign(playerId, campaignId);
    }

    @Override
    public void completeCampaign(UUID player, String campaignId) {
        campaignService.getCampaignStatus(player, campaignId).ifPresent(c -> {

            if (c != CampaignStatus.IN_PROGRESS) {
                return;
            }

            campaignService.updateStatus(player, campaignId, CampaignStatus.COMPLETED);
            campaignService.getTrackedCampaign(player)
                    .filter(campaignId::equals)
                    .ifPresent(ignored -> campaignService.clearTrackedCampaign(player));

            eventPublisher.publish(
                    new CampaignCompletedEvent(player, campaignId)
            );

            unlockEligibleCampaigns(player);
        });
    }

    @Override
    public void unlockEligibleCampaigns(UUID player) {
        campaignService.getCampaignsWithStatus(player, CampaignStatus.LOCKED)
                .stream()
                .filter(campaign ->
                        requirementsMet(player, campaign)
                ).forEach(campaign -> {

                    campaignService.updateStatus(player, campaign.getId(), CampaignStatus.AVAILABLE);

                    eventPublisher.publish(
                            new CampaignAvailableEvent(player, campaign.getId())
                    );
                });
    }

    /** Evaluates every requirement of a locked campaign against the player's campaign statuses. */
    private boolean requirementsMet(UUID player, Campaign campaign) {
        List<CampaignRequirement> requirements = campaign.getRequirements();

        if (requirements == null || requirements.isEmpty()) {
            return true;
        }

        return requirements.stream().allMatch(requirement ->
                switch (requirement.getType()) {
                    case CAMPAIGN_COMPLETED ->
                            campaignService
                                    .getCampaignStatus(player, requirement.getCampaign())
                                    .map(status -> status == CampaignStatus.COMPLETED)
                                    .orElse(false);
                }
        );
    }

    private boolean isAvailable(UUID playerId, String campaignId) {
        return campaignService.getCampaignStatus(playerId, campaignId)
                .map(status -> status == CampaignStatus.AVAILABLE)
                .orElse(false);
    }

    private void startCampaign(UUID playerId, String campaignId) {
        campaignService.updateStatus(playerId, campaignId, CampaignStatus.IN_PROGRESS);
        campaignService.trackCampaign(playerId, campaignId);
        eventPublisher.publish(new CampaignActivatedEvent(playerId, campaignId));
        questLifecycleService.unlockQuests(
                playerId,
                campaignRepository.getQuestKeys(campaignId)
        );
    }

}
