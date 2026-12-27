package io.github.kevinkowalczyk.adventara.quest.bukkit.listener;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.LocationVisitTracker;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.springframework.stereotype.Component;

/**
 * Forwards player arrivals from block-changing movement, teleports, world changes and respawns to
 * {@link LocationVisitTracker} only when the player has an open {@code VISIT_LOCATION} objective.
 * Portal arrivals are intentionally not handled via {@code PlayerPortalEvent} because its target
 * location is computed before portal search; {@link PlayerTeleportEvent} and
 * {@link PlayerChangedWorldEvent} report the actual arrival.
 */
@Component
@RequiredArgsConstructor
public class QuestLocationProgressListener implements Listener {

    private final LocationVisitTracker visits;

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        recordIfOpen(event.getPlayer().getUniqueId(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        recordIfOpen(event.getPlayer().getUniqueId(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        recordIfOpen(event.getPlayer().getUniqueId(), event.getPlayer().getLocation());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        recordIfOpen(event.getPlayer().getUniqueId(), event.getRespawnLocation());
    }

    private void recordIfOpen(UUID playerId, Location destination) {
        if (destination == null
                || destination.getWorld() == null
                || !visits.hasOpenObjectives(playerId)
                || !Double.isFinite(destination.getX())
                || !Double.isFinite(destination.getZ())) {
            return;
        }
        visits.recordArrival(
                playerId,
                new WorldPosition(destination.getWorld().getName(), destination.getX(), destination.getZ())
        );
    }
}
