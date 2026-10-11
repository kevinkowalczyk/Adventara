package de.htwsaar.stl.adventara.encounters.bukkit.adapter;

import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.model.EncounterStartResult;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Uses the existing notification queue, which dispatches through the player's scheduler. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class BukkitEncounterStartFeedback implements EncounterStartFeedback {
    private final NotificationManager notifications;
    private final NotificationFactory notificationFactory;

    @Override
    public void send(UUID playerId, EncounterStartResult result) {
        notifications.enqueue(playerId, notificationFactory.encounterStartFeedback(result));
    }
}
