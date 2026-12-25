package io.github.kevinkowalczyk.adventara.questui.bukkit.menu;

import io.github.kevinkowalczyk.adventara.bukkit.gui.MenuAction;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCard;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.card.QuestCardAction;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Turns prepared quest models into items and slot actions. */
public final class QuestMenuItems {

    private QuestMenuItems() {
    }

    public static ItemStack card(QuestCard card) {
        return MenuItems.icon(material(card.iconKey(), card.fallbackIconKey()),
                LoreRenderer.title(card.title(), card.style().color()), card.lore(), card.glint());
    }

    /** Binds each of the card's actions to its handler; actions without a handler are skipped. */
    public static MenuAction action(QuestCard card, Map<QuestCardAction, Runnable> handlers) {
        MenuAction.Builder builder = MenuAction.builder();
        card.actions().stream()
                .filter(handlers::containsKey)
                .forEach(action -> builder.on(action.click(), action.label(), handlers.get(action)));
        return builder.build();
    }

    /** Resolves a namespaced item key, falling back when it names no item (e.g. a crop block). */
    public static Material material(String key, String fallbackKey) {
        Material material = Material.matchMaterial(key);
        if (material != null && material.isItem() && !material.isAir()) {
            return material;
        }
        Material fallback = Material.matchMaterial(fallbackKey);
        return fallback != null && fallback.isItem() ? fallback : Material.PAPER;
    }
}
