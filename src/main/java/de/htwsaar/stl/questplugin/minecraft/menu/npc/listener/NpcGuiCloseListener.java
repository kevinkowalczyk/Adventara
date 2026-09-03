package de.htwsaar.stl.questplugin.minecraft.menu.npc.listener;

import de.htwsaar.stl.questplugin.minecraft.menu.npc.NpcQuestGuiController;
import de.htwsaar.stl.questplugin.minecraft.menu.npc.NpcQuestGuiMenu;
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

        controller.closeMenu(event.getPlayer().getUniqueId());

    }

}