package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu.card;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementDisplayStatus;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import java.time.ZoneId;

/**
 * Pure item metadata; only a persisted unlock grants rank color and glint. Achievements whose
 * prerequisites are missing show a gray placeholder icon instead of their category.
 */
public record AchievementCardModel(String title, String iconKey, Lore lore, int titleColor,
        boolean glint) {

    public static AchievementCardModel from(AchievementEntry entry, ZoneId zone) {
        var definition = entry.achievement();
        LoreBuilder lore = new LoreBuilder().text(definition.description()).blank()
                .text(definition.category() + " · " + AchievementMenuTexts.rank(definition.rank()))
                .progress(entry.displayProgress(), definition.requirement().requiredProgress())
                .blank().text(AchievementMenuTexts.status(entry.status()),
                        entry.completed() ? MenuColor.DONE : MenuColor.LOCKED);
        if (!entry.prerequisites().isEmpty()) {
            lore.blank().heading(AchievementMenuTexts.PREREQUISITES);
            entry.prerequisites().forEach(prerequisite -> lore.text(
                    AchievementMenuTexts.prerequisite(prerequisite),
                    prerequisite.met() ? MenuColor.DONE : MenuColor.ERROR));
        }
        if (entry.unlockedAt() != null) {
            lore.blank().text(AchievementMenuTexts.date(entry.unlockedAt(), zone));
        }
        String icon = entry.status() == AchievementDisplayStatus.BLOCKED
                ? AchievementIcons.BLOCKED : AchievementIcons.forCategory(definition.category());
        return new AchievementCardModel(definition.title(), icon,
                lore.build(), entry.completed() ? rankColor(definition.rank()) : 0x7A7A7A,
                entry.completed());
    }

    private static int rankColor(AchievementRank rank) {
        return switch (rank) {
            case BEGINNER -> 0xA0A0A0;
            case BRONZE -> 0xCD7F32;
            case SILVER -> 0xE0E0E0;
            case GOLD -> 0xFFC845;
            case DIAMOND -> 0x55D6E0;
        };
    }
}
