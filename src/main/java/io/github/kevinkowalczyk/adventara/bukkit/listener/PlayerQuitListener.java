package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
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
