package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.SkillView;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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

    public ItemStack createSkillItem(SkillView skillView) {
        SkillType skillType = skillView.skillType();

        ItemStack stack = new ItemStack(materialFor(skillType));
        ItemMeta meta = stack.getItemMeta();

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        meta.displayName(
                Component.text(GuiTextFormat.formatEnumName(skillType.name()), NamedTextColor.BLUE)
                        .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(buildLore(skillView));
        stack.setItemMeta(meta);
        return stack;
    }

    private List<Component> buildLore(SkillView skillView) {
        List<Component> lore = new ArrayList<>();

        lore.add(Component.text("Level: ", NamedTextColor.GRAY)
                .append(Component.text(skillView.level(), NamedTextColor.GOLD))
                .decoration(TextDecoration.ITALIC, false));

        lore.add(Component.empty());

        lore.add(Component.text("Experience: ", NamedTextColor.GRAY)
                .append(Component.text(skillView.experience(), NamedTextColor.AQUA))
                .append(Component.text("/", NamedTextColor.GRAY))
                .append(Component.text(skillView.experienceForNextLevel(), NamedTextColor.AQUA))
                .decoration(TextDecoration.ITALIC, false));

        List<Component> experienceSource = getExperienceSource(skillView.skillType());

        if (!experienceSource.isEmpty()) {
            lore.add(Component.empty());
            lore.addAll(experienceSource);
        }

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
            case COMBAT -> Material.IRON_SWORD;
            case MINING -> Material.IRON_PICKAXE;
            case FARMING -> Material.WHEAT;
            case WOODCUTTING -> Material.IRON_AXE;
        };
    }
}