package de.htwsaar.stl.adventara.quest.bukkit.menu.npc;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.delivery.application.port.inbound.QuestDeliveryUseCase;
import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.QuestTrackerService;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.TrackingFeedback;
import de.htwsaar.stl.adventara.quest.domain.events.status.NpcInteractionEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class NpcQuestGuiController {

    private final DomainEventPublisher eventPublisher;
    private final NpcQuestGuiManager manager;
    private final NpcQuestGuiService service;
    private final QuestTrackerService trackerService;
    private final QuestDeliveryUseCase deliveryService;
    private final PlatformTaskScheduler taskScheduler;

    /** May be called from any thread; creation, rendering and opening run on the next player tick. */
    public void openMenu(UUID player, String npcId, Component title) {
        taskScheduler.executeForPlayer(player, () -> openMenuInPlayerContext(player, npcId, title));
    }

    private void openMenuInPlayerContext(UUID player, String npcId, Component title) {
        Player targetPlayer = Bukkit.getPlayer(player);

        if (targetPlayer == null) {
            return;
        }

        NpcQuestGuiMenu menu = manager.open(player, npcId, title);
        service.renderMenu(menu, player);
        targetPlayer.openInventory(menu.getInventory());
    }

    /** Close events already run in the player context; remove only their exact holder immediately. */
    public void closeMenu(UUID player, NpcQuestGuiMenu menu) {
        manager.close(player, menu);
    }

    public void handleRightClick(UUID player, NpcQuestGuiMenu menu, int slot) {
        taskScheduler.executeForPlayer(player, () -> {
            if (manager.get(player).filter(current -> current == menu).isPresent()) {
                handleRightClickInPlayerContext(player, menu, slot);
            }
        });
    }

    private void handleRightClickInPlayerContext(UUID player, NpcQuestGuiMenu menu, int slot) {
        menu.getActionForSlot(slot)
                .map(NpcMenuAction::questKey)
                .ifPresent(questKey -> trackerService.toggleTracking(player, questKey, result -> {
                    Player viewer = Bukkit.getPlayer(player);
                    if (viewer != null) {
                        TrackingFeedback.show(viewer, result, questKey);
                    }
                }));
    }

    public void handleLeftClick(UUID player, NpcQuestGuiMenu menu, int slot) {
        taskScheduler.executeForPlayer(player, () -> {
            if (manager.get(player).filter(current -> current == menu).isPresent()) {
                handleLeftClickInPlayerContext(player, menu, slot);
            }
        });
    }

    private void handleLeftClickInPlayerContext(UUID player, NpcQuestGuiMenu menu, int slot) {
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
                    eventPublisher.publish(new NpcInteractionEvent(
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
