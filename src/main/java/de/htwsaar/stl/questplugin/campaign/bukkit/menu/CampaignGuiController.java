package de.htwsaar.stl.questplugin.campaign.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignInteractionEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Coordinates opening the menu and translating valid clicks into domain events. */
@Component
@RequiredArgsConstructor
public class CampaignGuiController {

    private final CampaignGuiManager manager;
    private final CampaignGuiService service;
    private final EventBus eventBus;

    public void openMenu(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return;
        }

        CampaignGuiMenu menu = manager.getOrCreate(playerId);
        service.render(menu, playerId);
        player.openInventory(menu.getInventory());
    }

    public void closeMenu(UUID playerId) {
        manager.close(playerId);
    }

    public void handleLeftClick(UUID playerId, CampaignGuiMenu menu, int slot) {
        if (menu.isPreviousPage(slot)) {
            menu.previousPage();
            return;
        }

        if (menu.isNextPage(slot)) {
            menu.nextPage();
            return;
        }

        menu.getSelectableCampaignId(slot).ifPresent(campaignId -> {
            eventBus.post(new CampaignInteractionEvent(playerId, campaignId));
            service.render(menu, playerId);
        });
    }
}