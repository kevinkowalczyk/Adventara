package de.htwsaar.stl.adventara.achievement.bukkit;

import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementGuiListener implements Listener {
    private final AchievementGui gui;

    @EventHandler public void click(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AchievementMenu menu) {
            event.setCancelled(true);
            gui.click(event.getWhoClicked().getUniqueId(), menu, event.getRawSlot());
        }
    }

    @EventHandler public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AchievementMenu) event.setCancelled(true);
    }

    @EventHandler public void close(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof AchievementMenu menu
                && menu.player().equals(event.getPlayer().getUniqueId()))
            gui.close(menu.player(), menu);
    }
}
