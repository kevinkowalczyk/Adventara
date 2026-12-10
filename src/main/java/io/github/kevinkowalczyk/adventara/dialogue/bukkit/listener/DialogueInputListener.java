package io.github.kevinkowalczyk.adventara.dialogue.bukkit.listener;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.DialogueMovementLock;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueConversationUseCase;
import io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound.DialogueSessionQuery;
import io.github.kevinkowalczyk.adventara.dialogue.domain.session.DialogueInput;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.*;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DialogueInputListener implements Listener {

    private final DialogueConversationUseCase conversations;
    private final DialogueSessionQuery sessions;
    private final DialogueMovementLock movementLock;
    private final Set<UUID> dialogueJumpPressed = ConcurrentHashMap.newKeySet();

    public DialogueInputListener(
            DialogueConversationUseCase conversations,
            DialogueSessionQuery sessions,
            DialogueMovementLock movementLock
    ) {
        this.conversations = conversations;
        this.sessions = sessions;
        this.movementLock = movementLock;
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        if (!event.getInput().isJump()) {
            dialogueJumpPressed.remove(playerId);
        } else if (sessions.isActive(playerId)) {
            dialogueJumpPressed.add(playerId);
        }

        Input held = event.getInput();
        conversations.handleInput(playerId, new DialogueInput(
                held.isForward(), held.isBackward(), held.isJump(), held.isSneak()));
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            conversations.endCurrent(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMove(PlayerMoveEvent event) {
        if (event instanceof PlayerTeleportEvent || !event.hasChangedPosition()) {
            return;
        }

        if (!movementLock.isLocked(event.getPlayer().getUniqueId())) {
            return;
        }

        Location previous = event.getFrom().clone();
        Location requested = event.getTo();

        previous.setYaw(requested.getYaw());
        previous.setPitch(requested.getPitch());
        event.setFrom(previous);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJump(PlayerJumpEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        boolean dialogueJump = dialogueJumpPressed.remove(playerId);

        if (movementLock.isLocked(playerId) || dialogueJump) {
            Location previous = event.getFrom().clone();
            Location requested = event.getTo();
            previous.setYaw(requested.getYaw());
            previous.setPitch(requested.getPitch());
            event.setFrom(previous);
            event.setCancelled(true);
        }
    }

    // Player should not receive other Chat messages, since it would disturb the dialogue
    @EventHandler
    public void onPlayerChat(AsyncChatEvent event) {
        event.viewers().removeIf(viewer ->
                viewer instanceof Player player && sessions.isActive(player.getUniqueId())
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        dialogueJumpPressed.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        if (!sessions.isActive(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (!sessions.isActive(event.getPlayer().getUniqueId())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onAttackEntity(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player) || !sessions.isActive(player.getUniqueId())) {
            return;
        }
        event.setCancelled(true);
    }

    @EventHandler
    public void onBlockDamage(BlockDamageEvent event) {
        if (sessions.isActive(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (sessions.isActive(event.getPlayer().getUniqueId())) {
            event.setCancelled(true);
        }
    }

}
