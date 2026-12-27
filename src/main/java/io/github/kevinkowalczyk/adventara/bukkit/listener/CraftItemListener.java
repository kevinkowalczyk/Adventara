package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.debug.CorrelationContext;
import io.github.kevinkowalczyk.adventara.debug.CorrelationScope;
import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

/**
 * Publishes items actually taken by a player from a crafting result slot. Previews, cancelled crafts,
 * automated crafters and unrelated inventory changes are ignored.
 */
@Component
@RequiredArgsConstructor
public class CraftItemListener implements Listener {

    private final GameplayActionRecorder progress;

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraftItem(CraftItemEvent event) {
        if (event.isCancelled() || event.getResult() == Event.Result.DENY) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (isEmpty(result)) {
            return;
        }
        int amount = takenAmount(event, player, result);
        if (amount <= 0) {
            return;
        }
        try (CorrelationScope ignored = CorrelationContext.open()) {
            progress.recordItemCraft(player.getUniqueId(), new ItemKey(result.getType().getKey().toString()), amount);
        }
    }

    /**
     * Computes the output amount actually taken by this click. Control-drop crafts every batch allowed by
     * the crafting matrix regardless of inventory space. Shift-clicks also craft a final batch that only
     * partially fits (dropping the remainder), bounded by ingredients, and return {@code 0} when the
     * inventory is completely full.
     */
    static int takenAmount(CraftItemEvent event, Player player, ItemStack result) {
        int perCraft = result.getAmount();
        if (perCraft <= 0) {
            return 0;
        }
        InventoryAction action = event.getAction();
        if (action == InventoryAction.NOTHING || action == InventoryAction.UNKNOWN) {
            return 0;
        }
        ClickType click = event.getClick();
        if (click == ClickType.CONTROL_DROP || action == InventoryAction.DROP_ALL_SLOT) {
            if (!isEmpty(event.getCursor())) {
                return 0;
            }
            return maxCraftsFromIngredients(event.getInventory().getMatrix()) * perCraft;
        }
        if (click == ClickType.DROP || action == InventoryAction.DROP_ONE_SLOT) {
            return isEmpty(event.getCursor()) ? perCraft : 0;
        }
        if (click == ClickType.NUMBER_KEY) {
            int button = event.getHotbarButton();
            if (button < 0 || button > 8) {
                return 0;
            }
            return isEmpty(player.getInventory().getItem(button)) ? perCraft : 0;
        }
        if (click == ClickType.SWAP_OFFHAND) {
            return isEmpty(player.getInventory().getItemInOffHand()) ? perCraft : 0;
        }
        if (event.isShiftClick() || action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            int ingredientCrafts = maxCraftsFromIngredients(event.getInventory().getMatrix());
            int fittingCrafts = maxCraftsThatFit(player.getInventory().getStorageContents(), result, perCraft);
            return Math.min(ingredientCrafts, fittingCrafts) * perCraft;
        }
        if (click != ClickType.LEFT && click != ClickType.RIGHT) {
            return 0;
        }
        ItemStack cursor = event.getCursor();
        if (isEmpty(cursor)) {
            return perCraft;
        }
        if (!cursor.isSimilar(result)) {
            return 0;
        }
        return cursor.getAmount() + perCraft <= cursor.getMaxStackSize() ? perCraft : 0;
    }

    private static int maxCraftsFromIngredients(ItemStack[] matrix) {
        if (matrix == null) {
            return 0;
        }
        int min = Integer.MAX_VALUE;
        for (ItemStack ingredient : matrix) {
            if (!isEmpty(ingredient)) {
                min = Math.min(min, ingredient.getAmount());
            }
        }
        return min == Integer.MAX_VALUE ? 0 : min;
    }

    private static int maxCraftsThatFit(ItemStack[] storageContents, ItemStack result, int perCraft) {
        int maxStack = result.getMaxStackSize();
        if (storageContents == null || maxStack <= 0) {
            return 0;
        }
        long freeSpace = 0;
        for (ItemStack slot : storageContents) {
            if (isEmpty(slot)) {
                freeSpace += maxStack;
            } else if (slot.isSimilar(result)) {
                freeSpace += Math.max(0, maxStack - slot.getAmount());
            }
        }
        if (freeSpace <= 0) {
            return 0;
        }
        long batches = (freeSpace + perCraft - 1) / perCraft;
        return (int) Math.min(Integer.MAX_VALUE, batches);
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.getType().isAir() || stack.getAmount() <= 0;
    }
}
