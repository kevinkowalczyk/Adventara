package de.htwsaar.stl.questplugin.minecraft.questmenu.listener;

import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestGuiController;
import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestGuiMenu;
import de.htwsaar.stl.questplugin.debug.CorrelationContext;
import de.htwsaar.stl.questplugin.debug.CorrelationScope;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestGuiClickListener implements Listener {

    private final QuestGuiController controller;

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof QuestGuiMenu menu) ) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        event.setCancelled(true);

        // if it's not the top inventory don't do anything
        if (event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            return;
        }

        ItemStack item = event.getCurrentItem();
        // if no item was clicked don't do anything
        if (item == null || item.getType().isAir()) {
            return;
        }

        try (CorrelationScope ignored = CorrelationContext.open()) {
            if (event.getClick().isLeftClick()) {
                controller.handleLeftClick(player.getUniqueId(), menu, event.getRawSlot());
                return;
            }

            if (event.getClick().isRightClick()) {
                controller.handleRightClick(player.getUniqueId(), menu, event.getRawSlot());
            }
        }

    }
}
