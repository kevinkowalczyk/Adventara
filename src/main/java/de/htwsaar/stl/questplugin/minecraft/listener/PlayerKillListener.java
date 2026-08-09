package de.htwsaar.stl.questplugin.minecraft.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
import de.htwsaar.stl.questplugin.minecraft.mapper.EntityKillMapper;
import lombok.RequiredArgsConstructor;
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

        mapper.resolve(entity.getType()).ifPresent(mapping ->
                eventBus.post(new EntityKillEvent(
                        player.getUniqueId(),
                        mapping.questTargetType(),
                        mapping.abilityGain()
                ))
        );

    }
}