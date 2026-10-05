package de.htwsaar.stl.adventara.achievement.bukkit.menu;

import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementEntry;
import java.util.List;

public record AchievementPage(List<AchievementEntry> entries, int pageIndex, int pageCount,
        int total, boolean ready, boolean failed) {
    public AchievementPage {
        entries = List.copyOf(entries);
    }
}
