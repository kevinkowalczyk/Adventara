package de.htwsaar.stl.adventara.notification.bukkit.listener;

import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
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
                        event.encounterId(), event.outcome())));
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
