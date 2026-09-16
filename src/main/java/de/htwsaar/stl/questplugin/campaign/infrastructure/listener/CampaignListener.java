package de.htwsaar.stl.questplugin.campaign.infrastructure.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignInteractionEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.events.status.QuestCompletedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Bridges campaign UI and quest-completion events to the campaign lifecycle.
 * Available campaigns are started, while in-progress campaigns are selected
 * for tracking. Other campaign states ignore UI interaction.
 */
@Component
@RequiredArgsConstructor
public class CampaignListener {

    private final CampaignLifecycleService lifecycleService;
    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;
    private final EventBus eventBus;

    @PostConstruct
    /** Registers this listener when the Spring context starts. */
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    /** Unregisters this listener when the Spring context shuts down. */
    public void destroy() {
        eventBus.unregister(this);
    }

    @Subscribe
    private void onCampaignInteraction(CampaignInteractionEvent event) {
        UUID player = event.getPlayer();
        String campaignId = event.getCampaignId();

        campaignService.getCampaignStatus(player, campaignId).ifPresent(status -> {
            if (status == CampaignStatus.AVAILABLE) {
                lifecycleService.activateCampaign(player, campaignId);
            } else if (status == CampaignStatus.IN_PROGRESS) {
                lifecycleService.selectCampaign(player, campaignId);
            }
        });
    }

    @Subscribe
    private void onQuestCompleted(QuestCompletedEvent event) {
        String questName = event.getQuest().getName();

        campaignRepository.findCampaignIdForQuest(questName)
                .flatMap(campaignRepository::findById)
                .filter(campaign -> campaign.getCompletion() != null)
                .filter(campaign -> questName.equals(
                        campaign.getCompletion().getFinalQuest()
                ))
                .ifPresent(campaign -> lifecycleService.completeCampaign(
                        event.getPlayer(),
                        campaign.getId()
                ));
    }
}
