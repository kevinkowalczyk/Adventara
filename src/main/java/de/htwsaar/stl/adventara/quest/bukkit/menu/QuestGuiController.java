package de.htwsaar.stl.adventara.quest.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QuestGuiController {

    private final EventBus eventBus;
    private final QuestGuiManager manager;
    private final QuestGuiService service;
    private final QuestTrackerService trackerService;

    public void openMenu(UUID player) {
        QuestGuiMenu menu = manager.getOrCreate(player);

        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        targetPlayer.openInventory(menu.getInventory());

        renderGuiMenu(player);
    }

    public void closeMenu(UUID player) {
        manager.close(player);
    }

    public void handleRightClick(UUID player, QuestGuiMenu menu, int slot) {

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

        trackerService.toggleTracking(player, questKey);
    }

    public void handleLeftClick(UUID player, QuestGuiMenu menu, int slot) {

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

        eventBus.post(new QuestInteractionEvent(player, questKey));
        renderGuiMenu(player);
    }

    private void renderGuiMenu(UUID player) {

        manager.get(player).ifPresent(menu -> {
            service.renderMenu(menu, player);
        });
    }
}
