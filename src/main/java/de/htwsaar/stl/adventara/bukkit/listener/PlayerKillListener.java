package de.htwsaar.stl.adventara.bukkit.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.quest.bukkit.mapper.EntityKillMapper;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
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

    private final EventBus eventBus;
    private final EntityKillMapper mapper;

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player player = event.getEntity().getKiller();
        Entity entity = event.getEntity();

        if (player == null) {
            return;
        }

        Location location = event.getEntity().getLocation();

        mapper.resolve(entity.getType()).ifPresent(mapping ->
                eventBus.post(
                        new EntityKillEvent(
                                player.getUniqueId(),
                                mapping.questTargetType(),
                                mapping.abilityGain(),
                                new WorldPosition(location.getWorld().getName(), location.getX(), location.getZ())
                ))
        );

    }
}