package de.htwsaar.stl.questplugin.minecraft.eventlistener;

import de.htwsaar.stl.questplugin.minecraft.menu.QuestGuiMenu;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class QuestGuiCloseListener implements Listener {

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof QuestGuiMenu menu)) {
            return;
        }

        menu.close();
    }
}
