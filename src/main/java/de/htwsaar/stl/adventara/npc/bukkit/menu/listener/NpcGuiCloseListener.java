package de.htwsaar.stl.adventara.npc.bukkit.menu.listener;

import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiController;
import de.htwsaar.stl.adventara.npc.bukkit.menu.NpcQuestGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NpcGuiCloseListener implements Listener {

    private final NpcQuestGuiController controller;

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof NpcQuestGuiMenu menu)) {
            return;
        }

        controller.closeMenu(event.getPlayer().getUniqueId(), menu);

    }

}