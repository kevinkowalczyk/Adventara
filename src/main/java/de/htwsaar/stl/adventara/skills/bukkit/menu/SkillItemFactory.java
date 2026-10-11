package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.GuiTextFormat;
import de.htwsaar.stl.adventara.skills.application.model.SkillProgress;
import de.htwsaar.stl.adventara.skills.domain.experience.Experience;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@org.springframework.stereotype.Component
public class SkillItemFactory {

    public ItemStack createSkillItem(SkillProgress skillView) {
        SkillType skillType = skillView.skillType();

        ItemStack stack = new ItemStack(materialFor(skillType));
        ItemMeta meta = stack.getItemMeta();

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        meta.displayName(
                Component.text(GuiTextFormat.formatEnumName(skillType.name()), NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false)
        );

        meta.lore(buildLore(skillView));
        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createBackgroundItem() {
        ItemStack item = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);

        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(" ").decoration(TextDecoration.ITALIC, false));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        item.setItemMeta(meta);
        return item;
    }

    private List<Component> buildLore(SkillProgress skillView) {
        List<Component> lore = new ArrayList<>();

        lore.add(Component.empty());

        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
                .append(Component.text(skillView.level(), NamedTextColor.GOLD))
                .decoration(TextDecoration.ITALIC, false));

        lore.add(Component.empty());

        lore.add(Component.text("Experience", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));

        lore.add(experienceProgress(skillView));

        lore.add(Component.text(Experience.format(skillView.experience()) + " / "
                        + Experience.format(skillView.experienceToNextLevel()), NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false));

        List<Component> experienceSource = getExperienceSource(skillView.skillType());

        if (!experienceSource.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(experienceSource);
        }

        lore.add(Component.empty());
        lore.add(Component.text("Left click to view abilities", NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        return lore;
    }

    private List<Component> getExperienceSource(SkillType skillType) {
        return switch (skillType) {
            case COMBAT -> getCombatExperienceSource();
            case MINING -> getMiningExperienceSource();
            case FARMING -> getFarmingExperienceSource();
            case WOODCUTTING -> getWoodcuttingExperienceSource();
        };
    }

    private List<Component> getCombatExperienceSource() {
        return List.of();
    }

    private List<Component> getMiningExperienceSource() {
        return List.of();
    }

    private List<Component> getFarmingExperienceSource() {
        return List.of();
    }

    private List<Component> getWoodcuttingExperienceSource() {
        return List.of();
    }

    private Material materialFor(SkillType skillType) {
        return switch (skillType) {
            case COMBAT -> Material.DIAMOND_SWORD;
            case MINING -> Material.DIAMOND_PICKAXE;
            case FARMING -> Material.WHEAT;
            case WOODCUTTING -> Material.DIAMOND_AXE;
        };
    }

    private Component experienceProgress(SkillProgress view) {
        double progress = (double) view.experience()
                / view.experienceToNextLevel();

        int totalBars = 8;
        int filled = (int) (progress * totalBars);
        filled = Math.clamp(filled, 0, totalBars);

        return Component.text(
                        "█".repeat(filled), NamedTextColor.GREEN
                )
                .append(
                        Component.text(
                                "░".repeat(totalBars - filled),
                                NamedTextColor.DARK_GRAY
                        )
                );
    }
}
