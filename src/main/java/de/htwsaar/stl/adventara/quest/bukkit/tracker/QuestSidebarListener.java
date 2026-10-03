package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestSidebarListener {

    private final EventBus eventBus;
    private final QuestTrackerService trackerService;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void teardown() {
        eventBus.unregister(this);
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
}
