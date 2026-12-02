package io.github.kevinkowalczyk.adventara.achievement.bukkit.menu;

import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementEntry;
import io.github.kevinkowalczyk.adventara.achievement.application.model.AchievementOverview;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Page;
import io.github.kevinkowalczyk.adventara.bukkit.gui.Pagination;
import java.util.List;
import java.util.Comparator;

/** Selects filtered display entries using the shared menu pagination contract. */
public final class AchievementPages {
    public static final int CONTENT_SIZE = 21;

    private AchievementPages() { }

    public static AchievementPage create(AchievementOverview overview, AchievementPageState state) {
        List<AchievementEntry> filteredEntries = overview.entries().stream()
                .filter(entry -> matchesCategory(entry, state.category()))
                .filter(entry -> matchesStatus(entry, state.status()))
                .toList();
        if (state.status() == AchievementStatusFilter.LOCKED) {
            filteredEntries = filteredEntries.stream()
                    .sorted(Comparator.comparingDouble(AchievementEntry::progressRatio).reversed()
                            .thenComparingInt(entry -> entry.achievement().sortOrder())
                            .thenComparing(entry -> entry.achievement().title())
                            .thenComparing(AchievementEntry::achievementId))
                    .toList();
        }
        Page<AchievementEntry> page = new Pagination<AchievementEntry>().page(
                filteredEntries, state.pageIndex(), CONTENT_SIZE);
        int pageCount = page.maxPage() + 1;
        state.clamp(pageCount);
        return new AchievementPage(page.entries(), page.currentPage(), pageCount,
                filteredEntries.size(), overview.ready(), overview.failed());
    }

    private static boolean matchesCategory(AchievementEntry entry, String category) {
        return category == null || category.equals(entry.achievement().category());
    }

    private static boolean matchesStatus(AchievementEntry entry, AchievementStatusFilter status) {
        return switch (status) {
            case ALL -> true;
            case LOCKED -> !entry.completed() && entry.prerequisitesMet();
            case BLOCKED -> !entry.completed() && !entry.prerequisitesMet();
            case UNLOCKED -> entry.completed();
        };
    }
}
