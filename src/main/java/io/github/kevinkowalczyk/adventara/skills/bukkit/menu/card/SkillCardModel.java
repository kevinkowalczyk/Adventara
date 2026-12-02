package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.skills.application.model.AbilityUpgradeView;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillRewardSource;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.NavigableMap;

/** Bukkit-free summary; experience is formatted from fixed-point stored units. */
public record SkillCardModel(SkillType skill, String title, String iconKey, Lore lore) {
    public static final List<SkillType> ORDER = List.of(
            SkillType.COMBAT, SkillType.MINING, SkillType.WOODCUTTING, SkillType.FARMING);

    public static SkillCardModel from(SkillProgress progress,
            NavigableMap<Integer, List<AbilityUpgradeView>> milestones,
            List<SkillRewardSource> sources) {
        LoreBuilder lore = new LoreBuilder().append(SkillMenuTexts.experience(progress));
        var next = milestones.higherEntry(progress.level());
        if (next != null) {
            lore.blank().text(SkillMenuTexts.next(next.getKey(),
                    SkillMenuTexts.upgrade(next.getValue().getFirst())));
            if (next.getValue().size() > 1) {
                lore.text(SkillMenuTexts.moreUpgrades(next.getValue().size() - 1));
            }
        }
        if (!sources.isEmpty()) {
            lore.blank().heading(SkillMenuTexts.BEST_SOURCES);
            sources.stream().limit(3).forEach(source ->
                    lore.text(SkillMenuTexts.source(source.displayName(), source.experienceUnits())));
        }
        return new SkillCardModel(progress.skillType(), SkillMenuTexts.name(progress.skillType())
                + " · " + SkillMenuTexts.level(progress.level()), icon(progress.skillType()), lore.build());
    }

    public static String icon(SkillType skill) {
        return switch (skill) {
            case COMBAT -> "minecraft:diamond_sword";
            case MINING -> "minecraft:diamond_pickaxe";
            case WOODCUTTING -> "minecraft:diamond_axe";
            case FARMING -> "minecraft:wheat";
        };
    }
}
