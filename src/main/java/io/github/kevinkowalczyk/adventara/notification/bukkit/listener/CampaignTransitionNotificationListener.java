package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.CampaignTransitionRecorder;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition.Kind;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Translates existing lifecycle events into application transition-notice facts. */
@Component
@RequiredArgsConstructor
public class CampaignTransitionNotificationListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final CampaignTransitionRecorder transitions;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onCampaignActivated(CampaignActivatedEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_ACTIVATED, event.getCampaignId().value());
    }

    @Subscribe
    public void onCampaignCompleted(CampaignCompletedEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_COMPLETED, event.getCampaignId().value());
    }

    @Subscribe
    public void onCampaignAvailable(CampaignAvailableEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_AVAILABLE, event.getCampaignId().value());
    }

    @Subscribe
    public void onCampaignTrackingChanged(CampaignTrackingChangedEvent event) {
        record(event.getPlayer(), Kind.TRACKING_CHANGED, event.getCampaignId().value());
    }

    @Subscribe
    public void onQuestReady(QuestReadyEvent event) {
        record(event.getPlayer(), Kind.QUEST_READY, event.getQuestId().value());
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        record(event.getPlayer(), Kind.QUEST_COMPLETED, event.getQuestId().value());
    }

    @Subscribe
    public void onQuestUnlocked(QuestUnlockedEvent event) {
        record(event.getPlayer(), Kind.QUEST_UNLOCKED, event.getQuestId().value());
    }

    @Subscribe
    public void onQuestActivated(QuestActivatedEvent event) {
        record(event.getPlayer(), Kind.QUEST_ACTIVATED, event.getQuestId().value());
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        transitions.logout(event.getPlayer());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }

    /** Passes only the recipient and immutable subject identifiers into coordination. */
    private void record(UUID playerId, Kind kind, String subjectId) {
        transitions.record(playerId, new CampaignTransition(kind, subjectId));
    }
}
