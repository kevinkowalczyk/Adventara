package de.htwsaar.stl.adventara.achievement.bukkit.menu;

import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementEntry;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.bukkit.gui.Page;
import de.htwsaar.stl.adventara.bukkit.gui.Pagination;
import java.util.List;

/** Selects filtered display entries using the shared menu pagination contract. */
public final class AchievementPages {
    public static final int CONTENT_SIZE = 45;

    private AchievementPages() { }

    public static AchievementPage create(AchievementOverview overview, AchievementPageState state) {
        List<AchievementEntry> filteredEntries = overview.entries().stream()
                .filter(entry -> matchesCategory(entry, state.category()))
                .filter(entry -> matchesStatus(entry, state.status()))
                .toList();
        Page<AchievementEntry> page = new Pagination<AchievementEntry>().page(
                filteredEntries, state.pageIndex(), CONTENT_SIZE);
        int pageCount = page.maxPage() + 1;
        state.clamp(pageCount);
        return new AchievementPage(page.entries(), page.currentPage(), pageCount,
                filteredEntries.size(), overview.ready(), overview.failed());
    }

    private static boolean matchesCategory(AchievementEntry entry, String category) {
        return category == null || category.equals(entry.achievement().getCategory());
    }

    private static boolean matchesStatus(AchievementEntry entry, AchievementStatusFilter status) {
        return switch (status) {
            case ALL -> true;
            case LOCKED -> !entry.completed();
            case UNLOCKED -> entry.completed();
        };
    }
}
