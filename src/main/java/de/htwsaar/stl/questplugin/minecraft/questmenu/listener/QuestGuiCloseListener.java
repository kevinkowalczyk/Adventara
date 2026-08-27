package de.htwsaar.stl.questplugin.minecraft.questmenu.listener;

import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestGuiController;
import de.htwsaar.stl.questplugin.minecraft.questmenu.QuestGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestGuiCloseListener implements Listener {

    private final QuestGuiController controller;

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof QuestGuiMenu menu)) {
            return;
        }

        controller.closeMenu(event.getPlayer().getUniqueId());
    }
}