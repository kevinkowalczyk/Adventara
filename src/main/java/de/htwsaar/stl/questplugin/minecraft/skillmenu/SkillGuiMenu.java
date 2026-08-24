package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.SkillView;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class SkillGuiMenu implements InventoryHolder {

    private final Inventory inventory;
    private final SkillItemFactory skillItemFactory;
    private final Map<Integer, SkillType> slotToSkill = new HashMap<>();
    private final ExperienceCurve experienceCurve;

    public SkillGuiMenu(SkillItemFactory skillItemFactory, ExperienceCurve experienceCurve) {
        this.experienceCurve = experienceCurve;
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Ability Menu"));
        this.skillItemFactory = skillItemFactory;
    }

    public void renderSkills(Map<SkillType, Skill> skills) {
        inventory.clear();
        slotToSkill.clear();

        List<SkillView> skillViews = skills
                .values()
                .stream()
                .map(skill -> {
                    SkillType skillType = skill.getSkillType();
                    int level = skill.getAbilityLevel();
                    int xp = skill.getCurrentExperience();

                    int requiredXp = experienceCurve.xpRequiredForLevel(
                            skill.getAbilityLevel()
                    );

                    return new  SkillView(skillType, level, xp, requiredXp);
                })
                .sorted(Comparator.comparing(skillView ->  skillView.skillType().name()))
                .toList();

        int slot = 0;
        for (SkillView view : skillViews) {
            inventory.setItem(slot,
                    skillItemFactory.createSkillItem(view));

            slotToSkill.put(slot, view.skillType());
            slot++;
        }
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
