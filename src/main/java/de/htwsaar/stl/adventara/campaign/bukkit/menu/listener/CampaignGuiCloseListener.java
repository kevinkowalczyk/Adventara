package de.htwsaar.stl.adventara.campaign.bukkit.menu.listener;

import de.htwsaar.stl.adventara.campaign.bukkit.menu.CampaignGuiController;
import de.htwsaar.stl.adventara.campaign.bukkit.menu.CampaignGuiMenu;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.springframework.stereotype.Component;

/** Releases a player's cached menu when the inventory is closed. */
@Component
@RequiredArgsConstructor
public class CampaignGuiCloseListener implements Listener {

    private final CampaignGuiController controller;

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof CampaignGuiMenu menu)) {
            return;
        }

        controller.closeMenu(event.getPlayer().getUniqueId(), menu);
    }
}
