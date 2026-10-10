package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerQuitListener implements Listener {

    private final DomainEventPublisher eventPublisher;

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent playerQuitEvent) {
        UUID player = playerQuitEvent.getPlayer().getUniqueId();

        eventPublisher.publish(new PlayerLeftEvent(player));
    }
}
