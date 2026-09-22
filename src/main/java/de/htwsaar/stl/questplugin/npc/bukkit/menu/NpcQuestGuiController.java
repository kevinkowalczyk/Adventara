package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.delivery.infrastructure.QuestDeliveryService;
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
    private final QuestDeliveryService deliveryService;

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
        menu.getActionForSlot(slot)
                .map(NpcMenuAction::questKey)
                .ifPresent(questKey -> trackerService.toggle(player, questKey));
    }

    public void handleLeftClick(UUID player, NpcQuestGuiMenu menu, int slot) {
        if (menu.isPageButton(slot)) {
            menu.changePage(slot);
            service.renderMenu(menu, player);
            return;
        }

        menu.getActionForSlot(slot).ifPresent(action ->
                handleAction(player, menu.getNpcId(), action)
        );

        manager.get(player).ifPresent(m -> service.renderMenu(m, player));
    }

    private void handleAction(UUID player, String npcId, NpcMenuAction action) {
        switch (action) {
            case NpcMenuAction.QuestInteraction interaction ->
                    eventBus.post(new NpcInteractionEvent(
                            player,
                            interaction.questKey(),
                            npcId
                    ));

            case NpcMenuAction.ItemDelivery delivery ->
                    delivery.objectiveKeys().forEach(objectiveKey ->
                            deliveryService.deliver(
                                    player,
                                    npcId,
                                    delivery.questKey(),
                                    objectiveKey
                            )
                    );
        }
    }
}
