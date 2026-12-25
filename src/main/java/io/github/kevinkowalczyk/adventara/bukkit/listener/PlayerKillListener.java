package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitEnemyKeyFactory;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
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
