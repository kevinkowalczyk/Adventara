package io.github.kevinkowalczyk.adventara.bukkit.gui;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuSounds;
import io.github.kevinkowalczyk.adventara.debug.CorrelationContext;
import io.github.kevinkowalczyk.adventara.debug.CorrelationScope;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.springframework.stereotype.Component;

/**
 * The single click and close listener for every {@link AdventaraMenu}. While such a menu is open,
 * no item can move in or out of either inventory: every click (including shift, double-click
 * collecting, number keys and off-hand swaps) and every drag is cancelled. Supported clicks on the
 * menu run their slot action in the player's context, provided the menu is still open then.
 */
@Component
@RequiredArgsConstructor
public class MenuClickListener implements Listener {

    private final PlatformTaskScheduler taskScheduler;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof AdventaraMenu menu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)
                || event.getClickedInventory() != menu.getInventory()) {
            return;
        }

        Optional<Runnable> handler = clickKind(event.getClick())
                .flatMap(click -> menu.actionAt(event.getSlot()).flatMap(action -> action.handler(click)));
        if (handler.isEmpty()) {
            return;
        }

        try (CorrelationScope ignored = CorrelationContext.open()) {
            taskScheduler.executeForPlayer(player.getUniqueId(), () -> {
                if (player.getOpenInventory().getTopInventory().getHolder() != menu) {
                    return;
                }
                MenuSounds.click(player);
                handler.get().run();
            });
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof AdventaraMenu) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof AdventaraMenu menu
                && event.getPlayer() instanceof Player player) {
            menu.onClose(player);
        }
    }

    /** Maps Bukkit clicks onto the clicks menus may bind; all others are ignored. */
    static Optional<ClickKind> clickKind(ClickType click) {
        return switch (click) {
            case LEFT -> Optional.of(ClickKind.LEFT);
            case RIGHT -> Optional.of(ClickKind.RIGHT);
            case SHIFT_LEFT -> Optional.of(ClickKind.SHIFT_LEFT);
            default -> Optional.empty();
        };
    }
}
