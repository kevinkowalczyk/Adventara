package io.github.kevinkowalczyk.adventara.skills.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.skills.application.model.AbilityUpgradeView;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import java.util.List;
import java.util.NavigableMap;
import java.util.stream.IntStream;

/** Fifteen nodes on a snake in the three content rows below the ability cards. */
public record SkillLevelRoad(int currentPage, int maxPage, List<SkillRoadTile> tiles) {
    public static final int ROWS = 3;
    public static final int COLUMNS = 7;
    public static final int PAGE_SIZE = 15;

    public SkillLevelRoad {
        tiles = List.copyOf(tiles);
    }

    public static int pageAt(int level) {
        return (Math.max(1, level) - 1) / PAGE_SIZE;
    }

    public static SkillLevelRoad from(SkillProgress progress,
            NavigableMap<Integer, List<AbilityUpgradeView>> milestones, int page) {
        int last = Math.max(progress.level(), milestones.isEmpty() ? 1 : milestones.lastKey());
        int maxPage = pageAt(last);
        int currentPage = Math.clamp(page, 0, maxPage);
        int first = currentPage * PAGE_SIZE + 1;
        List<SkillRoadTile> tiles = IntStream.range(0, PAGE_SIZE)
                .mapToObj(index -> tile(first + index, progress,
                        milestones.getOrDefault(first + index, List.of())))
                .toList();
        return new SkillLevelRoad(currentPage, maxPage, tiles);
    }

    private static SkillRoadTile tile(int level, SkillProgress progress,
            List<AbilityUpgradeView> upgrades) {
        boolean current = level == progress.level();
        boolean reached = level <= progress.level();
        LoreBuilder lore = new LoreBuilder();
        if (current) {
            lore.append(SkillMenuTexts.experience(progress));
        }
        upgrades.forEach(upgrade -> lore.text(SkillMenuTexts.upgrade(upgrade)));
        String icon = current ? "minecraft:nether_star" : !upgrades.isEmpty()
                ? "minecraft:experience_bottle" : reached
                ? "minecraft:lime_stained_glass_pane" : "minecraft:gray_stained_glass_pane";
        return new SkillRoadTile(level, icon, lore.build(), !current && upgrades.isEmpty(),
                current || reached && !upgrades.isEmpty());
    }
}
