package de.htwsaar.stl.questplugin.minecraft.skillmenu.listener;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiController;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillGuiClickListener implements Listener {

    private final SkillGuiController controller;

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SkillGuiMenu menu) ) {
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

        if (event.getClick().isLeftClick()) {
            controller.handleLeftClick(player.getUniqueId(), menu, event.getRawSlot());
        }
    }
}
