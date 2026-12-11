package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.NotificationManager;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/**
 * Queues encounter result titles for the player's originating active login and the answers
 * to their encounter start requests.
 */
@Component
@RequiredArgsConstructor
public class EncounterNotificationListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final NotificationManager notifications;
    private final NotificationFactory factory;
    private final PlayerLoadCoordinator playerLoads;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onEncounterFinished(EncounterFinishedEvent event) {
        var login = new PlayerLoadCoordinator.Session(event.playerId(), event.playerGeneration());
        playerLoads.applyIfCurrent(login, () -> notifications.enqueue(event.playerId(),
                factory.encounterFinished(
                        event.encounterId().value(), event.outcome())));
    }

    @Subscribe
    public void onStartAnswered(EncounterStartAnsweredEvent event) {
        notifications.enqueue(event.playerId(), factory.encounterStartFeedback(event.result()));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
