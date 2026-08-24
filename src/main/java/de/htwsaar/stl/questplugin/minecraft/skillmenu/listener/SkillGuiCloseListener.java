package de.htwsaar.stl.questplugin.minecraft.skillmenu.listener;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiController;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.SkillGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SkillGuiCloseListener implements Listener {

    private final SkillGuiController controller;

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof SkillGuiMenu menu)) {
            return;
        }

        controller.closeMenu(event.getPlayer().getUniqueId());
    }
}
