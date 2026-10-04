package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignInteractionEvent;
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
    private final PlatformTaskScheduler taskScheduler;

    /** May be called from any thread; creation, rendering and opening run on the next player tick. */
    public void openMenu(UUID playerId) {
        taskScheduler.executeForPlayer(playerId, () -> openMenuInPlayerContext(playerId));
    }

    private void openMenuInPlayerContext(UUID playerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return;
        }

        CampaignGuiMenu menu = manager.open(playerId);
        service.render(menu, playerId);
        player.openInventory(menu.getInventory());
    }

    /** Close events already run in the player context; remove only their exact holder immediately. */
    public void closeMenu(UUID playerId, CampaignGuiMenu menu) {
        manager.close(playerId, menu);
    }

    public void handleLeftClick(UUID playerId, CampaignGuiMenu menu, int slot) {
        taskScheduler.executeForPlayer(playerId, () -> {
            if (manager.get(playerId).filter(current -> current == menu).isPresent()) {
                handleLeftClickInPlayerContext(playerId, menu, slot);
            }
        });
    }

    private void handleLeftClickInPlayerContext(UUID playerId, CampaignGuiMenu menu, int slot) {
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