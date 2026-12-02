package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

/** Creates the shared menu items. Thin Bukkit glue around the platform-free lore model. */
public final class MenuItems {

    static final String HUB_LABEL = "⌂ Adventara";
    static final String BACK_LABEL = "⟵ Back";
    static final String CLOSE_LABEL = "✕ Close";
    static final String PREVIOUS_LABEL = "◀ Previous page";
    static final String NEXT_LABEL = "Next page ▶";

    private MenuItems() {
    }

    /** A black pane whose tooltip is hidden entirely. */
    public static ItemStack frame() {
        return hidden(Material.BLACK_STAINED_GLASS_PANE);
    }

    /** An item without any tooltip, e.g. a path segment or a disabled button. */
    public static ItemStack hidden(Material material) {
        ItemStack item = ItemStack.of(material);
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        return item;
    }

    public static ItemStack hub() {
        return icon(Material.NETHER_STAR, LoreRenderer.title(HUB_LABEL, MenuColor.READY),
                new LoreBuilder().text("All menus at a glance.").build(), false);
    }

    public static ItemStack back() {
        return icon(Material.ARROW, LoreRenderer.title(BACK_LABEL, MenuColor.TEXT), Lore.empty(), false);
    }

    public static ItemStack close() {
        return icon(Material.BARRIER, LoreRenderer.title(CLOSE_LABEL, MenuColor.ERROR), Lore.empty(), false);
    }

    /** A disabled page button turns into frame, so it neither shows a tooltip nor reacts. */
    public static ItemStack previousPage(boolean enabled) {
        return enabled
                ? icon(Material.SPECTRAL_ARROW, LoreRenderer.title(PREVIOUS_LABEL, MenuColor.TEXT), Lore.empty(), false)
                : frame();
    }

    public static ItemStack nextPage(boolean enabled) {
        return enabled
                ? icon(Material.SPECTRAL_ARROW, LoreRenderer.title(NEXT_LABEL, MenuColor.TEXT), Lore.empty(), false)
                : frame();
    }

    /** Shows the one-based page number; hidden for single-page lists. */
    public static ItemStack pageInfo(int currentPage, int pageCount) {
        if (pageCount <= 1) {
            return frame();
        }
        return icon(Material.PAPER,
                LoreRenderer.title("Page " + currentPage + " / " + pageCount, MenuColor.SECONDARY),
                Lore.empty(), false);
    }

    /** A tab; the selected one is gold and glints. */
    public static ItemStack tab(Material icon, String label, boolean selected, Lore lore) {
        return icon(icon, LoreRenderer.title(label, selected ? MenuColor.READY : MenuColor.TEXT), lore, selected);
    }

    public static ItemStack icon(Material material, String title, MenuColor color, Lore lore) {
        return icon(material, LoreRenderer.title(title, color), lore, false);
    }

    /** Creates an item with an italic-free name and lore, hiding vanilla attribute lines. */
    public static ItemStack icon(Material material, Component title, Lore lore, boolean glint) {
        return icon(material, 1, title, lore, glint);
    }

    public static ItemStack icon(Material material, int amount, Component title, Lore lore, boolean glint) {
        ItemStack item = ItemStack.of(material, Math.clamp(amount, 1, material.getMaxStackSize()));
        ItemMeta meta = item.getItemMeta();
        meta.displayName(title.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        meta.lore(LoreRenderer.render(lore));
        if (glint) {
            meta.setEnchantmentGlintOverride(true);
        }
        item.setItemMeta(meta);
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS)
                .build());
        return item;
    }
}
