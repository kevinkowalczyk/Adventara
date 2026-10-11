package de.htwsaar.stl.adventara.quest.bukkit.menu;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.TrackingFeedback;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestGuiController {

    private final DomainEventPublisher eventPublisher;
    private final QuestGuiManager manager;
    private final QuestGuiService service;
    private final QuestTrackerService trackerService;
    private final PlatformTaskScheduler taskScheduler;

    /** May be called from any thread; creation, rendering and opening run on the next player tick. */
    public void openMenu(UUID player) {
        taskScheduler.executeForPlayer(player, () -> openMenuInPlayerContext(player));
    }

    private void openMenuInPlayerContext(UUID player) {

        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        QuestGuiMenu menu = manager.open(player);
        service.renderMenu(menu, player);
        targetPlayer.openInventory(menu.getInventory());
    }

    /** Close events already run in the player context; remove only their exact holder immediately. */
    public void closeMenu(UUID player, QuestGuiMenu menu) {
        manager.close(player, menu);
    }

    public void handleRightClick(UUID player, QuestGuiMenu menu, int slot) {
        taskScheduler.executeForPlayer(player, () -> {
            if (manager.get(player).filter(current -> current == menu).isPresent()) {
                handleRightClickInPlayerContext(player, menu, slot);
            }
        });
    }

    private void handleRightClickInPlayerContext(UUID player, QuestGuiMenu menu, int slot) {
        if (menu.isShowingGuidanceDetails()) {
            return;
        }

        if (menu.isScopeFilterButton(slot)) {
            menu.backwardScopeFilter();
            renderGuiMenu(player);
            return;
        }

        if (menu.isFilterButton(slot)) {
            menu.backwardFilter();
            renderGuiMenu(player);
            return;
        }

        String questKey = menu.getQuestForSlot(slot);

        if (questKey == null) {
            return;
        }

        trackerService.toggleTracking(player, questKey, result -> {
            Player viewer = Bukkit.getPlayer(player);
            if (viewer != null) {
                TrackingFeedback.show(viewer, result, questKey);
            }
        });
    }

    public void handleLeftClick(UUID player, QuestGuiMenu menu, int slot) {
        taskScheduler.executeForPlayer(player, () -> {
            if (manager.get(player).filter(current -> current == menu).isPresent()) {
                handleLeftClickInPlayerContext(player, menu, slot);
            }
        });
    }

    private void handleLeftClickInPlayerContext(UUID player, QuestGuiMenu menu, int slot) {
        if (menu.isShowingGuidanceDetails()) {
            if (menu.isGuidanceBackButton(slot)) {
                menu.closeGuidanceDetails();
                renderGuiMenu(player);
            } else if (menu.isPageButton(slot)) {
                menu.changePage(slot);
                renderGuiMenu(player);
            }
            return;
        }

        if (menu.isGuidanceButton(slot)) {
            menu.openGuidanceDetails();
            renderGuiMenu(player);
            return;
        }

        if (menu.isScopeFilterButton(slot)) {
            menu.forwardScopeFilter();
            renderGuiMenu(player);
            return;
        }

        if (menu.isFilterButton(slot)) {
            menu.forwardFilter();
            renderGuiMenu(player);
            return;
        }

        if (menu.isPageButton(slot)) {
            menu.changePage(slot);
            renderGuiMenu(player);
            return;
        }

        String questKey = menu.getQuestForSlot(slot);

        if (questKey == null) {
            return;
        }

        eventPublisher.publish(new QuestInteractionEvent(player, questKey));
        renderGuiMenu(player);
    }

    private void renderGuiMenu(UUID player) {

        manager.get(player).ifPresent(menu -> {
            service.renderMenu(menu, player);
        });
    }
}
