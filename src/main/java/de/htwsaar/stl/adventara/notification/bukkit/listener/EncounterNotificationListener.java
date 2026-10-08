package de.htwsaar.stl.adventara.notification.bukkit.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationManager;
import de.htwsaar.stl.adventara.notification.bukkit.factory.NotificationFactory;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Queues encounter result titles only for the player's originating active login. */
@Component
@RequiredArgsConstructor
public class EncounterNotificationListener {

    private final NotificationManager notifications;
    private final NotificationFactory factory;
    private final PlayerLoadCoordinator playerLoads;
    private final EventBus events;

    @PostConstruct
    public void init() {
        events.register(this);
    }

    @PreDestroy
    public void destroy() {
        events.unregister(this);
    }

    @Subscribe
    public void onEncounterFinished(EncounterFinishedEvent event) {
        var login = new PlayerLoadCoordinator.Session(event.playerId(), event.playerGeneration());
        playerLoads.applyIfCurrent(login, () -> notifications.enqueue(event.playerId(),
                factory.encounterFinished(
                        event.encounterId(), event.outcome())));
    }
}
