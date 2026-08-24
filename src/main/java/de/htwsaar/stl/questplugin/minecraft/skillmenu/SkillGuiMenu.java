package de.htwsaar.stl.questplugin.minecraft.skillmenu;

import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityLevelView;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.AbilityView;
import de.htwsaar.stl.questplugin.minecraft.skillmenu.view.SkillView;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.experience.ExperienceCurve;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.*;


public class SkillGuiMenu implements InventoryHolder {

    private static final int LEVELS_PER_PAGE = 29;

    private static final int SKILLS_PAGE = 0;
    private static final int ABILITIES_PAGE = 1;
    private static final int ABILITY_LEVELS_PAGE = 2;

    private final static int PREVIOUS_PAGE = 45;
    private final static int NEXT_PAGE = 53;

    private final Inventory inventory;
    private final SkillItemFactory skillItemFactory;
    private final AbilityItemFactory abilityItemFactory;

    private final Map<Integer, SkillType> slotToSkill = new HashMap<>();
    private final Map<Integer, AbilityType> slotToAbility = new HashMap<>();
    private final ExperienceCurve experienceCurve;

    @Getter
    private int currentLevelsPage = 0;
    private int maxLevelsPage = 0;
    private int currentPage = SKILLS_PAGE;

    @Getter
    private SkillType currentSkillType;
    @Getter
    private AbilityType currentAbilityType;

    public SkillGuiMenu(SkillItemFactory skillItemFactory, AbilityItemFactory abilityItemFactory, ExperienceCurve experienceCurve) {
        this.abilityItemFactory = abilityItemFactory;
        this.experienceCurve = experienceCurve;
        this.inventory = Bukkit.createInventory(this, 54,
                Component.text("Ability Menu"));
        this.skillItemFactory = skillItemFactory;
    }

    public void renderSkills(Map<SkillType, Skill> skills) {

        resetInventory();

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

                    return new SkillView(skillType, level, xp, requiredXp);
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

        currentLevelsPage = 0;
        currentPage = SKILLS_PAGE;
    }

    public void renderAbilities(SkillType skillType, Set<AbilityType> abilities) {

        resetInventory();

        this.currentSkillType = skillType;

        List<AbilityView> abilityViews = abilities
                .stream()
                .map(AbilityView::new)
                .sorted(Comparator.comparing(AbilityView::abilityType))
                .toList();

        int slot = 0;
        for (AbilityView view : abilityViews) {
            inventory.setItem(slot,
                    abilityItemFactory.createAbilityItem(view));

            slotToAbility.put(slot, view.abilityType());
            slot++;
        }

        inventory.setItem(
                PREVIOUS_PAGE,
                abilityItemFactory.createPreviousPageItem()
        );

        currentLevelsPage = 0;
        currentPage = ABILITIES_PAGE;
    }

    public void renderAbilityLevels(
            NavigableMap<Integer, AbilityValue> levels, int playerSkillLevel, AbilityType abilityType) {

        if (abilityType != this.currentAbilityType) {
            this.currentLevelsPage = 0;
        }

        this.currentAbilityType = abilityType;

        resetInventory();

        List<AbilityLevelView> levelViews = new ArrayList<>();

        int MAX_LEVEL = levels.lastKey();

        for (int level = 1; level <= MAX_LEVEL; level++) {
            Map.Entry<Integer, AbilityValue> entry =
                    levels.floorEntry(level);

            if (entry == null) {
                continue;
            }

            boolean completed = level <= playerSkillLevel;

            levelViews.add(new AbilityLevelView(
                    level,
                    entry.getValue(),
                    completed
            ));
        }

        this.maxLevelsPage = Math.max(
                0,
                (int) Math.ceil((double) MAX_LEVEL / LEVELS_PER_PAGE) - 1
        );

        int start = currentLevelsPage * LEVELS_PER_PAGE;
        int end = Math.min(start + LEVELS_PER_PAGE, levelViews.size());

        int slot;
        for (int level = start; level < end; level++) {
            int localLevel = (level - start) + 1;

            slot = SnakeLayout.slotForLevel(localLevel);

            inventory.setItem(slot,
                    abilityItemFactory.createAbilityLevelItem(levelViews.get(level))
            );
        }

        inventory.setItem(PREVIOUS_PAGE, abilityItemFactory.createPreviousPageItem());

        if (currentLevelsPage < maxLevelsPage) {
            inventory.setItem(NEXT_PAGE, abilityItemFactory.createNextPageItem());
        }

        this.currentPage = ABILITY_LEVELS_PAGE;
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

    public boolean isLevelsPage() {
        return currentPage == ABILITY_LEVELS_PAGE;
    }

    public boolean isNextPage(int slot) {
        return slot == NEXT_PAGE;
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

    private void resetInventory() {
        inventory.clear();
        slotToSkill.clear();
        slotToAbility.clear();
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}