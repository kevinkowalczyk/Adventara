package io.github.kevinkowalczyk.adventara.campaign.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCompletionUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Completes a campaign when its final quest is completed. */
@Component
@RequiredArgsConstructor
public class CampaignListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final CampaignCompletionUseCase completions;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        completions.completeCampaignForFinalQuest(event.getPlayer(), event.getQuestId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
