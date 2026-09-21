package de.htwsaar.stl.questplugin.campaign.bukkit.menu.listener;

import de.htwsaar.stl.questplugin.campaign.bukkit.menu.CampaignGuiController;
import de.htwsaar.stl.questplugin.campaign.bukkit.menu.CampaignGuiMenu;
import de.htwsaar.stl.questplugin.debug.CorrelationContext;
import de.htwsaar.stl.questplugin.debug.CorrelationScope;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

/** Prevents inventory movement and forwards valid campaign-menu clicks. */
@Component
@RequiredArgsConstructor
public class CampaignGuiClickListener implements Listener {

    private final CampaignGuiController controller;

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CampaignGuiMenu menu)) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        event.setCancelled(true);

        if (event.getRawSlot() >= event.getView().getTopInventory().getSize()) {
            return;
        }

        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType().isAir() || !event.getClick().isLeftClick()) {
            return;
        }

        try (CorrelationScope ignored = CorrelationContext.open()) {
            controller.handleLeftClick(player.getUniqueId(), menu, event.getRawSlot());
        }
    }
}
