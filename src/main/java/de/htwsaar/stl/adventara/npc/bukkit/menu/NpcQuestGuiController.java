package de.htwsaar.stl.adventara.npc.bukkit.menu;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import de.htwsaar.stl.adventara.delivery.infrastructure.service.QuestDeliveryService;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.quest.domain.events.status.NpcInteractionEvent;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.LinkedHashSet;
import java.util.Set;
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
                .ifPresent(questKey -> trackerService.toggleTracking(player, questKey));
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

            case NpcMenuAction.ItemDelivery delivery -> {
                Set<DeliveryResult> results = new LinkedHashSet<>();
                delivery.objectiveKeys().forEach(objectiveKey -> results.add(
                        deliveryService.deliver(player, npcId, delivery.questKey(), objectiveKey)
                ));

                Player targetPlayer = Bukkit.getPlayer(player);
                if (targetPlayer != null && !results.isEmpty()) {
                    targetPlayer.sendMessage(deliveryFeedback(results));
                }
            }
        }
    }

    private Component deliveryFeedback(Set<DeliveryResult> results) {
        Component message = Component.text("Delivery: ", NamedTextColor.GOLD);
        boolean first = true;

        for (DeliveryResult result : results) {
            if (!first) {
                message = message.append(Component.text(" ", NamedTextColor.GRAY));
            }
            message = message.append(Component.text(
                    deliveryMessage(result),
                    result == DeliveryResult.SUCCESS ? NamedTextColor.GREEN : NamedTextColor.RED
            ));
            first = false;
        }
        return message;
    }

    private String deliveryMessage(DeliveryResult result) {
        return switch (result) {
            case SUCCESS -> "Items delivered. Check your quest progress for the remaining amount.";
            case QUEST_NOT_FOUND -> "This quest is no longer available.";
            case QUEST_NOT_ACTIVE -> "Activate this quest before delivering items.";
            case OBJECTIVE_NOT_FOUND -> "This delivery objective is no longer available.";
            case WRONG_NPC -> "These items must be delivered to a different NPC.";
            case NOT_ENOUGH_ITEMS -> "You have no matching items to deliver.";
            case ALREADY_COMPLETED -> "You have already delivered everything for this objective.";
            case PLAYER_NOT_AVAILABLE -> "Your inventory is currently unavailable. Please try again.";
        };
    }
}
