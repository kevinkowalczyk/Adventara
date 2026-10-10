package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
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
    public void onProgressUpdatedEvent(ProgressUpdatedEvent event) {
        trackerService.requestSidebarRefresh(event.getPlayer());
    }

    @Subscribe
    public void onQuestReadyEvent(QuestReadyEvent event) {
        trackerService.untrackQuest(event.getPlayer(), event.getQuestKey());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
