package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityView;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.SkillView;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.*;


public class SkillGuiMenu implements InventoryHolder {

    static final int SKILLS_PAGE = 0;
    static final int ABILITIES_PAGE = 1;

    private final Inventory inventory;
    private final SkillItemFactory skillItemFactory;
    private final AbilityItemFactory abilityItemFactory;

    private final Map<Integer, SkillType> slotToSkill = new HashMap<>();
    private final Map<Integer, AbilityType> slotToAbility = new HashMap<>();
    private final ExperienceCurve experienceCurve;

    private final static int PREVIOUS_PAGE = 45;

    private int currentPage = SKILLS_PAGE;

    public SkillGuiMenu(SkillItemFactory skillItemFactory, AbilityItemFactory abilityItemFactory, ExperienceCurve experienceCurve) {
        this.abilityItemFactory = abilityItemFactory;
        this.experienceCurve = experienceCurve;
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Ability Menu"));
        this.skillItemFactory = skillItemFactory;
    }

    public void renderSkills(Map<SkillType, Skill> skills) {
        inventory.clear();
        slotToSkill.clear();
        slotToAbility.clear();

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

        currentPage = SKILLS_PAGE;
    }

    public void renderAbilities(Set<AbilityType> abilities) {
        inventory.clear();
        slotToSkill.clear();
        slotToAbility.clear();

        List<AbilityView> abilityViews = abilities
                .stream()
                .map(ability -> {

                    return new AbilityView(ability);
                })
                .sorted(Comparator.comparing(AbilityView::abilityType))
                .toList();

        int slot = 0;
        for (AbilityView view : abilityViews) {
            inventory.setItem(slot,
                    abilityItemFactory.createAbilityItem(view));

            slotToAbility.put(slot, view.abilityType());
            slot++;
        }

        inventory.setItem(PREVIOUS_PAGE, abilityItemFactory.createPreviousPageItem());

        currentPage = ABILITIES_PAGE;
    }

    public SkillType getSkillTypeForSlot(int slot) {
        return slotToSkill.get(slot);
    }

    public AbilityType getAbilityTypeForSlot(int slot) {
        return slotToAbility.get(slot);
    }

    public boolean isPageBack(int slot) {
        return slot == PREVIOUS_PAGE;
    }

    public boolean isSkillsPage() {
        return currentPage == SKILLS_PAGE;
    }

    public boolean isAbilitiesPage() {
        return currentPage == ABILITIES_PAGE;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
