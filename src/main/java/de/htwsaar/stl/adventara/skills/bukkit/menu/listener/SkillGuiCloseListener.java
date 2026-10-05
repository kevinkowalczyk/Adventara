package de.htwsaar.stl.adventara.skills.bukkit.menu.listener;

import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiController;
import de.htwsaar.stl.adventara.skills.bukkit.menu.SkillGuiMenu;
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
        if (!(event.getInventory().getHolder() instanceof SkillGuiMenu menu)
                || event.getInventory() != menu.getInventory()) {
            return;
        }

        // Resizing replaces the inventory while retaining the same menu holder.
        controller.closeMenu(event.getPlayer().getUniqueId(), menu);
    }
}
