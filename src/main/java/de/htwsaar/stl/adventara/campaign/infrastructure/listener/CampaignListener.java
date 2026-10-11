package de.htwsaar.stl.adventara.campaign.infrastructure.listener;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/**
 * Bridges campaign UI and quest-completion events to the campaign lifecycle.
 * Available campaigns are started, while in-progress campaigns are selected
 * for tracking. Other campaign states ignore UI interaction.
 */
@Component
@RequiredArgsConstructor
public class CampaignListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final CampaignLifecycleService lifecycleService;
    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaignRepository;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onCampaignInteraction(CampaignInteractionEvent event) {
        UUID player = event.getPlayer();
        String campaignId = event.getCampaignId();

        campaignState.getCampaignStatus(player, campaignId).ifPresent(status -> {
            if (status == CampaignStatus.AVAILABLE) {
                lifecycleService.activateCampaign(player, campaignId);
            } else if (status == CampaignStatus.IN_PROGRESS) {
                lifecycleService.selectCampaign(player, campaignId);
            }
        });
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        String questKey = event.getQuestKey();

        campaignRepository.findCampaignIdForQuest(questKey)
                .flatMap(campaignRepository::findById)
                .filter(campaign -> campaign.getCompletion() != null)
                .filter(campaign -> questKey.equals(
                        campaign.getCompletion().getFinalQuest()
                ))
                .ifPresent(campaign -> lifecycleService.completeCampaign(
                        event.getPlayer(),
                        campaign.getId()
                ));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
