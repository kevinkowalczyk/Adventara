package de.htwsaar.stl.questplugin.minecraft.eventlistener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.HandleProgressEvent;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlayerKillListener implements Listener {

    private final EventBus eventBus;

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Player player = event.getEntity().getKiller();
        Entity entity = event.getEntity();

        if (player == null) {
            return;
        }

        if (entity.getType() ==  EntityType.ZOMBIE) {
            eventBus.post(new HandleProgressEvent(player.getUniqueId(), QuestTargetType.GOBLIN));
        }
    }
}