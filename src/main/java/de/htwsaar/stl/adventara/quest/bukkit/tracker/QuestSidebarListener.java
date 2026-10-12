package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.campaign.domain.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignUntrackedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLoadedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.tracking.GuidanceSidebarPreferenceChangedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.domain.events.GuidanceDisplayStatusChangedEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestSidebarListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final QuestTrackerService trackerService;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onPlayerLeftEvent(PlayerLeftEvent event) {
        trackerService.removePlayer(event.getPlayer());
    }

    @Subscribe
    public void onPlayerLoadedEvent(PlayerLoadedEvent event) {
        trackerService.playerLoaded(event.getPlayer());
    }

    @Subscribe
    public void onProgressUpdatedEvent(ProgressUpdatedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onQuestStatusUpdatedEvent(QuestStatusUpdatedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onQuestCompletedEvent(QuestCompletedEvent event) {
        trackerService.untrackQuest(event.getPlayer(), event.getQuestKey());
    }

    @Subscribe
    public void onCampaignTrackingChangedEvent(CampaignTrackingChangedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onCampaignUntrackedEvent(CampaignUntrackedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onCampaignActivatedEvent(CampaignActivatedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onCampaignAvailableEvent(CampaignAvailableEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onCampaignCompletedEvent(CampaignCompletedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onSidebarPreferenceChangedEvent(GuidanceSidebarPreferenceChangedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onGuidanceDisplayStatusChanged(GuidanceDisplayStatusChangedEvent event) {
        trackerService.requestSidebarRefresh(event.playerId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
