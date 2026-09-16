package de.htwsaar.stl.questplugin.campaign.infrastructure;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Enforces campaign state transitions. A campaign can start only from
 * {@code AVAILABLE}; completion is accepted only from {@code IN_PROGRESS}.
 * Relevant changes are published on the application event bus.
 */
@Service
@RequiredArgsConstructor
public class CampaignLifecycleServiceImpl implements CampaignLifecycleService {

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;
    private final QuestLifecycleService questLifecycleService;
    private final EventBus eventBus;

    @Override
    public void activateCampaign(UUID player, String campaignId) {
        campaignService.getCampaignStatus(player, campaignId).ifPresent(c -> {

            if (c != CampaignStatus.AVAILABLE) {
                return;
            }

            campaignService.updateStatus(player, campaignId, CampaignStatus.IN_PROGRESS);

            eventBus.post(
                    new CampaignActivatedEvent(player, campaignId)
            );

            questLifecycleService.unlockQuests(
                    player,
                    campaignRepository.getQuestNames(campaignId)
            );
        });
    }

    @Override
    public void completeCampaign(UUID player, String campaignId) {
        campaignService.getCampaignStatus(player, campaignId).ifPresent(c -> {

            if (c != CampaignStatus.IN_PROGRESS) {
                return;
            }

            campaignService.updateStatus(player, campaignId, CampaignStatus.COMPLETED);

            eventBus.post(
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

                    eventBus.post(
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
}
