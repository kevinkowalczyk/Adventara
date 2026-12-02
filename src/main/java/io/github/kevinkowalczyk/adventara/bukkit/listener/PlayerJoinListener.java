package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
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
