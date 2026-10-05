package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.skills.bukkit.menu.view.AbilityLevelView;
import de.htwsaar.stl.adventara.skills.bukkit.menu.view.AbilityView;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
public class AbilityItemFactory {

    public ItemStack createPageItem(int currentPage, int totalPages) {
        ItemStack item = new ItemStack(Material.PAPER);

        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                Component.text(
                        "Page " + currentPage + "/" + totalPages,
                        NamedTextColor.GOLD
                ).decoration(TextDecoration.ITALIC, false)
        );

        item.setItemMeta(meta);
        return item;
    }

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
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Left click to view levels", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.ITALIC, false)
        ));

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createAbilityLevelItem(AbilityLevelView view, int playerSkillLevel) {
        ItemStack item = getItem(view, playerSkillLevel);

        ItemMeta meta = item.getItemMeta();

        meta.displayName(
                getLevelDisplayName(view.completed(), view.level())
        );

        List<Component> lore = new ArrayList<>();

        if (view.upgraded()) {
            lore.add(levelUpgrade());
        }

        lore.add(statusLine(view.completed()));

        lore.add(Component.empty());

        if (view.upgraded()) {
            lore.add(valueLine(view));
        }

        meta.lore(lore);
        item.setItemMeta(meta);

        return item;
    }

    public Component getLevelDisplayName(boolean completed, int level) {
        return completed
                ?  Component.text("Level: " + level, NamedTextColor.GREEN)
                : Component.text("Level: " + level, NamedTextColor.RED);
    }

    private static @NonNull ItemStack getItem(AbilityLevelView view, int playerSkillLevel) {
        Material material;

        if (view.level() == playerSkillLevel) {
            material = Material.BLUE_STAINED_GLASS_PANE;
        } else if (view.upgraded()) {
            material = view.completed()
                    ? Material.LIME_STAINED_GLASS_PANE
                    : Material.RED_STAINED_GLASS_PANE;
        } else {
            material = view.completed()
                    ? Material.BLACK_STAINED_GLASS_PANE
                    : Material.GRAY_STAINED_GLASS_PANE;
        }

        return new ItemStack(material);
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

    private Component levelUpgrade() {
        return Component.text("★ Ability Upgrade", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false);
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