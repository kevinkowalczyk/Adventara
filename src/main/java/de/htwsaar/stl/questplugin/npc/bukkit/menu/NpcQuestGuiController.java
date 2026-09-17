package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.status.NpcInteractionEvent;
import de.htwsaar.stl.questplugin.minecraft.tracker.QuestTrackerService;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class NpcQuestGuiController {

    private final EventBus eventBus;
    private final NpcQuestGuiManager manager;
    private final NpcQuestGuiService service;
    private final QuestTrackerService trackerService;

    public void openMenu(UUID player, String npcId, Component title) {
        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        NpcQuestGuiMenu menu = manager.open(player, npcId, title);
        targetPlayer.openInventory(menu.getInventory());

        service.renderMenu(menu, player);
    }

    public void closeMenu(UUID player) {
        manager.close(player);
    }

    public void handleRightClick(UUID player, NpcQuestGuiMenu menu, int slot) {
        String questKey = menu.getQuestForSlot(slot);

        if (questKey == null) {
            return;
        }

        trackerService.toggle(player, questKey);
    }

    public void handleLeftClick(UUID player, NpcQuestGuiMenu menu, int slot) {
        if (menu.isPageButton(slot)) {
            menu.changePage(slot);
            service.renderMenu(menu, player);
            return;
        }

        String questKey = menu.getQuestForSlot(slot);

        if (questKey == null) {
            return;
        }

        eventBus.post(new NpcInteractionEvent(player, questKey, menu.getNpcId()));

        manager.get(player).ifPresent(m -> service.renderMenu(m, player));
    }
}
