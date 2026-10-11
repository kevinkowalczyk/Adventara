package de.htwsaar.stl.adventara.campaign.bukkit.menu;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignInteractionEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Coordinates opening the menu and translating valid clicks into domain events. */
@Component
@RequiredArgsConstructor
public class CampaignGuiController {

    private final CampaignGuiManager manager;
    private final CampaignGuiService service;
    private final DomainEventPublisher eventPublisher;
    private final PlatformTaskScheduler taskScheduler;

    /** May be called from any thread; creation, rendering and opening run on the next player tick. */
    public void openMenu(UUID playerId) {
        taskScheduler.executeForPlayer(playerId, () -> openMenuInPlayerContext(playerId));
    }

    /** Resolves and renders the menu only after the player's scheduled context begins. */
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

    /** Mutates only the current holder and dispatches campaign selection events. */
    private void handleLeftClickInPlayerContext(UUID playerId, CampaignGuiMenu menu, int slot) {
        if (menu.isGuidanceButton(slot)) {
            menu.toggleGuidancePage();
            return;
        }

        if (menu.isPageButton(slot)) {
            menu.changePage(slot);
            return;
        }

        menu.getSelectableCampaignId(slot).ifPresent(campaignId -> {
            eventPublisher.publish(new CampaignInteractionEvent(playerId, campaignId));
            service.render(menu, playerId);
        });
    }
}
