package de.htwsaar.stl.questplugin.dialogue.bukkit;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Component
public class DialogueInputListener implements Listener {

    private final DialogueSessionService sessions;
    private final DialogueFreezeManager freezeManager;
    private final Set<UUID> dialogueJumpPressed = new HashSet<>();

    public DialogueInputListener(
            DialogueSessionService sessions,
            DialogueFreezeManager freezeManager
    ) {
        this.sessions = sessions;
        this.freezeManager = freezeManager;
    }

    @EventHandler
    public void onInput(PlayerInputEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        if (!event.getInput().isJump()) {
            dialogueJumpPressed.remove(playerId);
        } else if (sessions.isActive(playerId)) {
            dialogueJumpPressed.add(playerId);
        }

        sessions.handleInput(playerId, event.getInput().isForward(),
                event.getInput().isBackward(), event.getInput().isJump(), event.getInput().isSneak());
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (event.isSneaking()) {
            sessions.endCurrent(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMove(PlayerMoveEvent event) {
        if (event instanceof PlayerTeleportEvent || !event.hasChangedPosition()) {
            return;
        }

        Location locked = freezeManager.lockedLocation(event.getPlayer().getUniqueId());
        Location requested = event.getTo();
        if (locked == null || requested == null) {
            return;
        }

        locked.setYaw(requested.getYaw());
        locked.setPitch(requested.getPitch());
        event.setFrom(locked.clone());
        event.setTo(locked);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJump(PlayerJumpEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        boolean dialogueJump = dialogueJumpPressed.remove(playerId);

        if (freezeManager.isFrozen(playerId) || dialogueJump) {
            event.setCancelled(true);
        }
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
