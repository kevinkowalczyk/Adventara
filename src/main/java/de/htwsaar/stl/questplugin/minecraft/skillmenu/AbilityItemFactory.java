package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityLevelView;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityView;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AbilityItemFactory {

    public ItemStack createAbilityItem(AbilityView abilityView) {
        String abilityName = abilityView.abilityType().name();

        ItemStack stack = new ItemStack(Material.ZOMBIE_HEAD);
        ItemMeta meta = stack.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text(abilityName, NamedTextColor.RED));

        stack.setItemMeta(meta);

        return stack;
    }

    public ItemStack createNextPageItem() {
        Material material = Material.GREEN_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                net.kyori.adventure.text.Component.text("Next Page", NamedTextColor.GREEN)
        );

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createAbilityLevelItem(AbilityLevelView abilityLevelView) {
        ItemStack item = abilityLevelView.completed()
                ? new ItemStack(Material.LIME_STAINED_GLASS_PANE)
                : new ItemStack(Material.RED_STAINED_GLASS_PANE);

        ItemMeta meta = item.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text(
                "Level: " + abilityLevelView.level(), NamedTextColor.GOLD
        ));

        meta.lore(List.of(
                net.kyori.adventure.text.Component.text(
                        "Chance: " + abilityLevelView.value().value() * 100, NamedTextColor.BLUE
                )
        ));

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createPreviousPageItem() {
        Material material = Material.RED_WOOL;

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                net.kyori.adventure.text.Component.text("Previous Page", NamedTextColor.RED)
        );

        item.setItemMeta(meta);
        return item;
    }
}
