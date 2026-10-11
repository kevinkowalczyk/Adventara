package de.htwsaar.stl.adventara.campaign.infrastructure.listener;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignCompletionUseCase;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignInteractionUseCase;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Translates campaign UI and quest-completion events into campaign lifecycle calls. */
@Component
@RequiredArgsConstructor
public class CampaignListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final CampaignInteractionUseCase interactions;
    private final CampaignCompletionUseCase completions;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onCampaignInteraction(CampaignInteractionEvent event) {
        interactions.interact(event.getPlayer(), event.getCampaignId());
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        completions.completeCampaignForFinalQuest(event.getPlayer(), event.getQuestKey());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
