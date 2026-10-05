package de.htwsaar.stl.adventara.skills.bukkit.menu;

import de.htwsaar.stl.adventara.skills.bukkit.menu.view.AbilityLevelView;
import de.htwsaar.stl.adventara.skills.bukkit.menu.view.AbilityView;
import de.htwsaar.stl.adventara.skills.bukkit.menu.view.SkillView;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;

public class SkillGuiMenu implements InventoryHolder {

    private static final int PAGE_INFO_SLOT = 49;

    private static final int PREVIOUS_PAGE = 45;
    private static final int NEXT_PAGE = 53;

    private static final int LEVELS_PER_PAGE = 29;
    private static final int LEVEL_INVENTORY_SIZE = 54;

    private Inventory inventory;
    private final SkillItemFactory skillItemFactory;
    private final AbilityItemFactory abilityItemFactory;
    private final ExperienceCurve experienceCurve;

    private final Map<Integer, SkillType> slotToSkill = new HashMap<>();
    private final Map<Integer, AbilityType> slotToAbility = new HashMap<>();

    @Getter
    private int currentLevelsPage = 0;
    private int maxLevelsPage = 0;

    @Getter
    private GuiPage currentPage = GuiPage.SKILLS;

    @Getter
    private SkillType currentSkillType;

    @Getter
    private AbilityType currentAbilityType;

    public SkillGuiMenu(
            SkillItemFactory skillItemFactory,
            AbilityItemFactory abilityItemFactory,
            ExperienceCurve experienceCurve
    ) {
        this.abilityItemFactory = abilityItemFactory;
        this.experienceCurve = experienceCurve;
        this.inventory = Bukkit.createInventory(this,
                SkillSelectionLayout.inventorySize(SkillType.values().length),
                Component.text("Skill Menu"));
        this.skillItemFactory = skillItemFactory;
    }

    public void renderSkills(Map<SkillType, Skill> skills) {
        resetInventory(SkillSelectionLayout.inventorySize(skills.size()));
        renderBackground();

        List<SkillView> skillViews = skills
                .values()
                .stream()
                .map(skill -> {
                    SkillType skillType = skill.getSkillType();
                    int level = skill.getAbilityLevel();
                    long xp = skill.getCurrentExperience();

                    long requiredXp = experienceCurve.xpRequiredForLevel(
                            skill.getAbilityLevel()
                    );

                    return new SkillView(skillType, level, xp, requiredXp);
                })
                .sorted(Comparator.comparing(skillView -> skillView.skillType().name()))
                .toList();

        for (int index = 0; index < skillViews.size(); index++) {
            SkillView view = skillViews.get(index);
            int slot = SkillSelectionLayout.slotForItem(index, skillViews.size());
            inventory.setItem(slot, skillItemFactory.createSkillItem(view));
            slotToSkill.put(slot, view.skillType());
        }

        currentPage = GuiPage.SKILLS;
    }

    public void renderAbilities(SkillType skillType, Set<AbilityType> abilities) {
        resetInventory(SkillSelectionLayout.inventorySize(abilities.size()));
        renderBackground();

        this.currentSkillType = skillType;

        List<AbilityView> abilityViews = abilities
                .stream()
                .map(AbilityView::new)
                .sorted(Comparator.comparing(AbilityView::abilityType))
                .toList();

        for (int index = 0; index < abilityViews.size(); index++) {
            AbilityView view = abilityViews.get(index);
            int slot = SkillSelectionLayout.slotForItem(index, abilityViews.size());
            inventory.setItem(slot, abilityItemFactory.createAbilityItem(view));
            slotToAbility.put(slot, view.abilityType());
        }

        inventory.setItem(backButtonSlot(), abilityItemFactory.createPreviousPageItem());

        currentPage = GuiPage.ABILITIES;
    }

    public void renderAbilityLevels(
            AbilityType abilityType,
            NavigableMap<Integer, AbilityValue> levels,
            int playerSkillLevel) {

        if (abilityType != this.currentAbilityType) {
            this.currentLevelsPage = 0;
        }

        this.currentAbilityType = abilityType;

        resetInventory(LEVEL_INVENTORY_SIZE);

        List<AbilityLevelView> levelViews = new ArrayList<>();
        int maxLevel = levels.lastKey();

        for (int level = 1; level <= maxLevel; level++) {
            Map.Entry<Integer, AbilityValue> entry = levels.floorEntry(level);

            if (entry == null) {
                continue;
            }

            boolean completed = level <= playerSkillLevel;

            boolean upgraded = levels.containsKey(level);

            levelViews.add(new AbilityLevelView(
                    level,
                    entry.getValue(),
                    completed,
                    upgraded,
                    abilityType.getValueFormat())
            );
        }

        this.maxLevelsPage = Math.max(
                0,
                (int) Math.ceil((double) levelViews.size() / LEVELS_PER_PAGE) - 1
        );
        this.currentLevelsPage = Math.min(currentLevelsPage, maxLevelsPage);

        int start = currentLevelsPage * LEVELS_PER_PAGE;
        int end = Math.min(start + LEVELS_PER_PAGE, levelViews.size());

        for (int i = start; i < end; i++) {
            int localLevel = (i - start) + 1;
            int slot = SnakeLayout.slotForLevel(localLevel);
            inventory.setItem(slot,
                    abilityItemFactory.createAbilityLevelItem(levelViews.get(i), playerSkillLevel)
            );
        }

        renderLevelsToolbar();

        this.currentPage = GuiPage.ABILITY_LEVELS;
    }

    private void renderLevelsToolbar() {
        for (int slot = PREVIOUS_PAGE; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, skillItemFactory.createBackgroundItem());
        }
        inventory.setItem(PREVIOUS_PAGE, abilityItemFactory.createPreviousPageItem());

        if (currentLevelsPage < maxLevelsPage) {
            inventory.setItem(NEXT_PAGE, abilityItemFactory.createNextPageItem());
        }

        inventory.setItem(PAGE_INFO_SLOT, abilityItemFactory.createPageItem(
                currentLevelsPage + 1, maxLevelsPage + 1)
        );
    }

    public SkillType getSkillTypeForSlot(int slot) {
        return slotToSkill.get(slot);
    }

    public AbilityType getAbilityTypeForSlot(int slot) {
        return slotToAbility.get(slot);
    }

    public boolean isPageBack(int slot) {
        return currentPage != GuiPage.SKILLS && slot == backButtonSlot();
    }

    public boolean isNextPage(int slot) {
        return currentPage == GuiPage.ABILITY_LEVELS && slot == NEXT_PAGE;
    }

    public void increaseLevelsPage() {
        if (currentLevelsPage < maxLevelsPage) {
            currentLevelsPage++;
        }
    }

    public void decreaseLevelsPage() {
        if (currentLevelsPage > 0) {
            currentLevelsPage--;
        }
    }

    private int backButtonSlot() {
        return inventory.getSize() - 9;
    }

    private void renderBackground() {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, skillItemFactory.createBackgroundItem());
        }
    }

    private void resetInventory(int size) {
        if (inventory.getSize() != size) {
            inventory = Bukkit.createInventory(this, size, Component.text("Skill Menu"));
        }
        inventory.clear();
        slotToSkill.clear();
        slotToAbility.clear();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
