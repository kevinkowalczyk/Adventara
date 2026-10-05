package de.htwsaar.stl.adventara.achievement.bukkit;

import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementGuiListener implements Listener {
    private final AchievementMenuController controller;

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AchievementGui menu) {
            event.setCancelled(true);
            controller.click(event.getWhoClicked().getUniqueId(), menu,
                    event.getRawSlot(), event.getClick());
        }
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AchievementGui) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void close(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof AchievementGui menu
                && menu.player().equals(event.getPlayer().getUniqueId())) {
            controller.close(menu.player(), menu);
        }
    }
}
