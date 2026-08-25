package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityLevelView;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityView;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
public class AbilityItemFactory {

    public ItemStack createAbilityItem(AbilityView abilityView) {
        AbilityType abilityType = abilityView.abilityType();

        ItemStack stack = new ItemStack(materialFor(abilityType));
        ItemMeta meta = stack.getItemMeta();

        meta.displayName(
                Component.text(GuiTextFormat.formatEnumName(abilityType.name()), NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
                Component.text("Value: ", NamedTextColor.GRAY)
                        .append(Component.text(abilityType.getValueFormat().label(), NamedTextColor.BLUE))
                        .decoration(TextDecoration.ITALIC, false)
        ));

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createAbilityLevelItem(AbilityLevelView view) {
        ItemStack item = new ItemStack(view.completed()
                ? Material.LIME_STAINED_GLASS_PANE
                : Material.RED_STAINED_GLASS_PANE);

        ItemMeta meta = item.getItemMeta();
        meta.displayName(
                Component.text("Level " + view.level(), NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false)
        );

        List<Component> lore = new ArrayList<>();
        lore.add(statusLine(view.completed()));
        lore.add(Component.empty());
        lore.add(valueLine(view));

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createPreviousPageItem() {
        return navigationItem(Material.RED_WOOL, "« Previous Page", NamedTextColor.RED);
    }

    public ItemStack createNextPageItem() {
        return navigationItem(Material.GREEN_WOOL, "Next Page »", NamedTextColor.GREEN);
    }

    private Component valueLine(AbilityLevelView view) {
        String formatted = view.valueFormat().format(view.value().value());
        return Component.text(view.valueFormat().label() + ": ", NamedTextColor.GRAY)
                .append(Component.text(formatted, NamedTextColor.BLUE))
                .decoration(TextDecoration.ITALIC, false);
    }

    private Component statusLine(boolean completed) {
        return completed
                ? Component.text("✔ Unlocked", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
                : Component.text("✘ Locked", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false);
    }

    private ItemStack navigationItem(Material material, String text, NamedTextColor color) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(
                Component.text(text, color).decoration(TextDecoration.ITALIC, false)
        );
        item.setItemMeta(meta);
        return item;
    }

    private Material materialFor(AbilityType type) {
        return switch (type.getValueFormat()) {
            case DURATION_SECONDS -> Material.CLOCK;
            case CHANCE_PERCENT -> Material.NETHER_STAR;
            case MULTIPLIER -> Material.EXPERIENCE_BOTTLE;
            case FLAT_AMOUNT -> Material.IRON_INGOT;
        };
    }
}