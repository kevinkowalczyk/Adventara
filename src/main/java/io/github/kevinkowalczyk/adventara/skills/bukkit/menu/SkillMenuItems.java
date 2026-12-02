package io.github.kevinkowalczyk.adventara.skills.bukkit.menu;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/** Resolves platform-free card keys only while rendering on the server. */
public final class SkillMenuItems {
    private SkillMenuItems() { }

    public static Material material(String key) {
        Material material = Material.matchMaterial(key);
        return material != null && material.isItem() ? material : Material.PAPER;
    }

    public static ItemStack card(String key, String title, Lore lore, MenuColor color, boolean glint) {
        return MenuItems.icon(material(key), LoreRenderer.title(title, color), lore, glint);
    }
}
