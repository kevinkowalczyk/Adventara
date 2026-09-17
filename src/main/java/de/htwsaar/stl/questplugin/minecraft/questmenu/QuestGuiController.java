package de.htwsaar.stl.questplugin.minecraft.questmenu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.status.QuestInteractionEvent;
import de.htwsaar.stl.questplugin.minecraft.tracker.QuestTrackerService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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

        String questName = menu.getQuestForSlot(slot);

        if (questName == null) {
            return;
        }

        trackerService.toggle(player, questName);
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

        String questName = menu.getQuestForSlot(slot);

        if (questName == null) {
            return;
        }

        eventBus.post(new QuestInteractionEvent(player, questName));
        renderGuiMenu(player);
    }

    private void renderGuiMenu(UUID player) {

        manager.get(player).ifPresent(menu -> {
            service.renderMenu(menu, player);
        });
    }
}
