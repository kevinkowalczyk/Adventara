package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.springframework.stereotype.Component;

@Component
public class DialogueQuitListener implements Listener {

    private final DialogueConversationUseCase conversations;

    public DialogueQuitListener(DialogueConversationUseCase conversations) {
        this.conversations = conversations;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        conversations.endCurrent(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        conversations.endCurrent(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        conversations.endCurrent(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        conversations.endCurrent(event.getPlayer().getUniqueId());
    }
}
