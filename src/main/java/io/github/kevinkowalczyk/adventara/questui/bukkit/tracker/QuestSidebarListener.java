package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignUntrackedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.tracking.GuidanceSidebarPreferenceChangedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.domain.events.GuidanceDisplayStatusChangedEvent;
import io.github.kevinkowalczyk.adventara.skills.domain.events.LevelUpEvent;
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
        trackerService.untrackQuest(event.getPlayer(), event.getQuestId());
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

    /** Skill levels can satisfy quest requirements and so change the story's next step. */
    @Subscribe
    public void onLevelUpEvent(LevelUpEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    /** Encounter results change which dialogue choices the story guidance points to. */
    @Subscribe
    public void onEncounterStatusUpdatedEvent(EncounterStatusUpdatedEvent event) {
        trackerService.requestSidebarRefresh(event.player());
    }

    /** Only the route line changed; the rest of the sidebar is reused. */
    @Subscribe
    public void onGuidanceDisplayStatusChanged(GuidanceDisplayStatusChangedEvent event) {
        trackerService.requestRouteRefresh(event.playerId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
