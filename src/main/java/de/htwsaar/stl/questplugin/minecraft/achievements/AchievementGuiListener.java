package de.htwsaar.stl.questplugin.minecraft.achievements;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.springframework.stereotype.Component;

@Component
public class AchievementGuiListener implements Listener {

    @EventHandler
    public void onPlayerClickEvent(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof AchievementGui achievementGui) ) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        event.setCancelled(true);
    }
}