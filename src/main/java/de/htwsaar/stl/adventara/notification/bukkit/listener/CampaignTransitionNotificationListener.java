package de.htwsaar.stl.adventara.notification.bukkit.listener;

import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.notification.application.port.inbound.CampaignTransitionNotificationPort;
import de.htwsaar.stl.adventara.notification.application.model.CampaignTransition.Kind;
import de.htwsaar.stl.adventara.notification.application.model.CampaignTransition;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestActivatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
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
    private final CampaignTransitionNotificationPort coordinator;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onCampaignActivated(CampaignActivatedEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_ACTIVATED, event.getCampaignId());
    }

    @Subscribe
    public void onCampaignCompleted(CampaignCompletedEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_COMPLETED, event.getCampaignId());
    }

    @Subscribe
    public void onCampaignAvailable(CampaignAvailableEvent event) {
        record(event.getPlayer(), Kind.CAMPAIGN_AVAILABLE, event.getCampaignId());
    }

    @Subscribe
    public void onCampaignTrackingChanged(CampaignTrackingChangedEvent event) {
        record(event.getPlayer(), Kind.TRACKING_CHANGED, event.getCampaignId());
    }

    @Subscribe
    public void onQuestReady(QuestReadyEvent event) {
        record(event.getPlayer(), Kind.QUEST_READY, event.getQuestKey());
    }

    @Subscribe
    public void onQuestCompleted(QuestCompletedEvent event) {
        record(event.getPlayer(), Kind.QUEST_COMPLETED, event.getQuest().getId());
    }

    @Subscribe
    public void onQuestUnlocked(QuestUnlockedEvent event) {
        record(event.getPlayer(), Kind.QUEST_UNLOCKED, event.getQuestKey());
    }

    @Subscribe
    public void onQuestActivated(QuestActivatedEvent event) {
        record(event.getPlayer(), Kind.QUEST_ACTIVATED, event.getQuestKey());
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        coordinator.logout(event.getPlayer());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }

    /** Passes only the recipient and immutable subject identifiers into coordination. */
    private void record(UUID playerId, Kind kind, String subjectId) {
        coordinator.record(playerId, new CampaignTransition(kind, subjectId));
    }
}
