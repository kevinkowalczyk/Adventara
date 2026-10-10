package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class PlayerJoinListener implements Listener {

    private final DomainEventPublisher eventPublisher;

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        eventPublisher.publish(new PlayerJoinedEvent(player.getUniqueId()));
    }
}
