package de.htwsaar.stl.adventara.achievement.bukkit.menu.card;

import de.htwsaar.stl.adventara.achievement.application.model.AchievementEntry;
import de.htwsaar.stl.adventara.achievement.application.model.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.bukkit.gui.lore.Lore;
import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreBuilder;

/** Counts unlocks across the whole catalogue, regardless of the active filter. */
public record AchievementHeaderModel(String title, Lore lore) {
    public static AchievementHeaderModel from(AchievementOverview overview) {
        long unlocked = overview.entries().stream().filter(AchievementEntry::completed).count();
        LoreBuilder lore = new LoreBuilder();
        for (AchievementRank rank : AchievementRank.values()) {
            long count = overview.entries().stream().filter(AchievementEntry::completed)
                    .filter(entry -> entry.achievement().rank() == rank).count();
            lore.text(AchievementMenuTexts.rank(rank) + " " + count);
        }
        return new AchievementHeaderModel(AchievementMenuTexts.summary(unlocked, overview.entries().size()),
                lore.build());
    }
}
