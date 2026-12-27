package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.LocationVisitTracker;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Keeps {@link LocationVisitTracker} synchronized with player sessions and quest lifecycle events. */
@Component
@RequiredArgsConstructor
public class LocationVisitEventListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final LocationVisitTracker visits;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onPlayerLoaded(PlayerLoadedEvent event) {
        visits.onPlayerLoaded(event.getPlayer());
    }

    @Subscribe
    public void onPlayerLeft(PlayerLeftEvent event) {
        visits.onPlayerLeft(event.getPlayer());
    }

    @Subscribe
    public void onQuestStatusUpdated(QuestStatusUpdatedEvent event) {
        visits.onQuestStatusUpdated(event.getPlayer(), event.getQuestId(), event.getNewStatus());
    }

    @Subscribe
    public void onQuestActivated(QuestActivatedEvent event) {
        visits.onQuestActivated(event.getPlayer(), event.getQuestId());
    }

    @Subscribe
    public void onProgressUpdated(ProgressUpdatedEvent event) {
        visits.onProgressUpdated(event.getPlayer(), event.getQuestId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
