package de.htwsaar.stl.adventara.bukkit.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PlayerQuitListener implements Listener {

    private final EventBus eventBus;

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent playerQuitEvent) {
        UUID player = playerQuitEvent.getPlayer().getUniqueId();

        eventBus.post(new PlayerLeftEvent(player));
    }
}