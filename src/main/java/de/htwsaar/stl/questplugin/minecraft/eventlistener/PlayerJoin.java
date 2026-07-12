package de.htwsaar.stl.questplugin.minecraft.eventlistener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

@RequiredArgsConstructor
public class PlayerJoin implements Listener {

    private final EventBus eventBus;

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        eventBus.post(new PlayerJoinedEvent(player.getUniqueId()));
    }
}