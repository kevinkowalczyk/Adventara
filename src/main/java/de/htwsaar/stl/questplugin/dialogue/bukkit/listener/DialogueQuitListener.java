package de.htwsaar.stl.questplugin.dialogue.bukkit.listener;

import de.htwsaar.stl.questplugin.dialogue.bukkit.DialogueSessionService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.springframework.stereotype.Component;

@Component
public class DialogueQuitListener implements Listener {

    private final DialogueSessionService sessions;

    public DialogueQuitListener(DialogueSessionService sessions) {
        this.sessions = sessions;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.endCurrent(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        sessions.endCurrent(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        sessions.endCurrent(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        sessions.endCurrent(event.getPlayer().getUniqueId());
    }
}
