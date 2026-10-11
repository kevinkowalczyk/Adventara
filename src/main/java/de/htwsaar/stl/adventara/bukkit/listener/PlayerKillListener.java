package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import de.htwsaar.stl.adventara.gameplay.bukkit.adapter.BukkitEnemyKeyFactory;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerKillListener implements Listener {

    private final GameplayActionRecorder progress;
    private final BukkitEnemyKeyFactory sourceFactory;

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player player = event.getEntity().getKiller();
        Entity entity = event.getEntity();

        if (player == null) {
            return;
        }

        Location location = event.getEntity().getLocation();

        var source = sourceFactory.capture(entity.getType());
        var position = new WorldPosition(
                location.getWorld().getName(), location.getX(), location.getZ()
        );
        source.ifPresent(key -> progress.recordEntityKill(player.getUniqueId(), key, position));

    }
}
