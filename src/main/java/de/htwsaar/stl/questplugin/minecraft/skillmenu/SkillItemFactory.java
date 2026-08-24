package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.SkillView;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SkillItemFactory {

    public ItemStack createSkillItem(SkillView skillView) {
        SkillType skillType = skillView.skillType();

        ItemStack stack = new ItemStack(Material.ZOMBIE_HEAD);
        ItemMeta meta = stack.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text(skillType.name(), NamedTextColor.BLUE));
        meta.lore(setDescription(skillView));

        stack.setItemMeta(meta);

        return stack;
    }

    private List<net.kyori.adventure.text.Component> setDescription(SkillView skillView) {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        lore.add(net.kyori.adventure.text.Component.text("Level: ", NamedTextColor.GRAY)
                        .append(net.kyori.adventure.text.Component.text(skillView.level(), NamedTextColor.GRAY)));

        lore.add(net.kyori.adventure.text.Component.empty());

        lore.add(net.kyori.adventure.text.Component.text("Experience: ", NamedTextColor.GRAY)
                .append(net.kyori.adventure.text.Component.text(skillView.experience(), NamedTextColor.GRAY))
                        .append(net.kyori.adventure.text.Component.text("/", NamedTextColor.GRAY))
                .append(net.kyori.adventure.text.Component.text(skillView.experienceForNextLevel(), NamedTextColor.GRAY)));

        lore.add(net.kyori.adventure.text.Component.empty());

        lore.addAll(getExperienceSource(skillView.skillType()));

        return lore;
    }

    private List<net.kyori.adventure.text.Component> getExperienceSource(SkillType skillType) {
        return switch (skillType) {
            case COMBAT ->  getCombatExperienceSource();
            case MINING ->  getMiningExperienceSource();
            case FARMING -> getFarmingExperienceSource();
            case WOODCUTTING -> getWoodcuttingExperienceSource();
        };
    }

    private List<net.kyori.adventure.text.Component> getCombatExperienceSource() {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        return lore;
    }

    private List<net.kyori.adventure.text.Component> getMiningExperienceSource() {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        return lore;
    }

    private List<net.kyori.adventure.text.Component> getFarmingExperienceSource() {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        return lore;
    }

    private List<net.kyori.adventure.text.Component> getWoodcuttingExperienceSource() {
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();

        return lore;
    }
}
