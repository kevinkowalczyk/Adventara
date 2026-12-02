package io.github.kevinkowalczyk.adventara.bukkit.gui;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuSounds;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Base of all menus built on the kit: a 54-slot inventory whose slots map to {@link MenuAction}s.
 * {@link MenuClickListener} cancels every click and dispatches it to the slot's action in the
 * player's context; subclasses only describe what each slot shows and does in {@link #draw()}.
 *
 * <p>Menus are created, rendered and clicked only in the viewing player's context.</p>
 */
public abstract class AdventaraMenu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, MenuAction> actions = new HashMap<>();
    private ItemStack[] buffer;

    protected AdventaraMenu(Component title) {
        this.inventory = Bukkit.createInventory(this, MenuLayout.SIZE, title);
    }

    /** Describes every slot; unset slots show frame. Called by {@link #render()}. */
    protected abstract void draw();

    /** Redraws all slots at once, so the view never flickers through an empty state. */
    public final void render() {
        actions.clear();
        buffer = new ItemStack[MenuLayout.SIZE];
        Arrays.fill(buffer, MenuItems.frame());
        try {
            draw();
            inventory.setContents(buffer);
        } finally {
            buffer = null;
        }
    }

    /** Renders the menu and shows it to the player. */
    public void open(Player player) {
        render();
        player.openInventory(inventory);
        MenuSounds.open(player);
    }

    /** Sets a slot that shows information only. */
    public final void set(int slot, ItemStack item) {
        actions.remove(slot);
        if (buffer != null) {
            buffer[slot] = item;
        } else {
            inventory.setItem(slot, item);
        }
    }

    /** Sets a slot that reacts to the clicks bound in {@code action}. */
    public final void set(int slot, ItemStack item, MenuAction action) {
        set(slot, item);
        actions.put(slot, action);
    }

    /**
     * Shows the toolbar's page buttons and number; disabled buttons become frame.
     *
     * @param goToPage called with the zero-based target page
     */
    protected final void pager(int currentPage, int maxPage, IntConsumer goToPage) {
        boolean hasPrevious = currentPage > 0;
        boolean hasNext = currentPage < maxPage;
        if (hasPrevious) {
            set(MenuLayout.PREVIOUS_PAGE, MenuItems.previousPage(true),
                    MenuAction.onLeft(() -> goToPage.accept(currentPage - 1)));
        }
        set(MenuLayout.PAGE_INFO, MenuItems.pageInfo(currentPage + 1, maxPage + 1));
        if (hasNext) {
            set(MenuLayout.NEXT_PAGE, MenuItems.nextPage(true),
                    MenuAction.onLeft(() -> goToPage.accept(currentPage + 1)));
        }
    }

    /** Places the given items on the slots in order; extra items are ignored. */
    protected final void fill(List<Integer> slots, List<ItemStack> items) {
        for (int index = 0; index < Math.min(slots.size(), items.size()); index++) {
            set(slots.get(index), items.get(index));
        }
    }

    public Optional<MenuAction> actionAt(int slot) {
        return Optional.ofNullable(actions.get(slot));
    }

    /** Called in the player's context after the inventory was closed or replaced. */
    public void onClose(Player player) {
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
