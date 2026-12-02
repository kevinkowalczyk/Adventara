package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import java.util.List;

public record AchievementPage(List<AchievementEntry> entries, int pageIndex, int pageCount,
        int total, boolean ready, boolean failed) {
    public AchievementPage {
        entries = List.copyOf(entries);
    }
}
