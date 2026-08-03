package de.htwsaar.stl.questplugin.minecraft.menu.listener;

import de.htwsaar.stl.questplugin.minecraft.menu.QuestGuiController;
import de.htwsaar.stl.questplugin.minecraft.menu.QuestGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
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

        controller.handleClick(player.getUniqueId(), menu, event.getRawSlot());
    }
}