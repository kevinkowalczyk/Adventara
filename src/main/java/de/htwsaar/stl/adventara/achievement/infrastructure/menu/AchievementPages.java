package de.htwsaar.stl.adventara.achievement.infrastructure.menu;

import de.htwsaar.stl.adventara.achievement.domain.model.*;

public final class AchievementPages {
    public static final int CONTENT_SIZE = 45;
    private AchievementPages() {}

    public static AchievementPage create(AchievementOverview overview, AchievementPageState state) {
        var filtered = overview.entries().stream()
                .filter(entry -> state.category() == null || state.category().equals(entry.achievement().getCategory()))
                .filter(entry -> switch (state.status()) {
                    case ALL -> true;
                    case LOCKED -> !entry.completed();
                    case UNLOCKED -> entry.completed();
                }).toList();
        int pageCount = Math.max(1, (filtered.size() + CONTENT_SIZE - 1) / CONTENT_SIZE);
        state.clamp(pageCount);
        int first = state.pageIndex() * CONTENT_SIZE;
        return new AchievementPage(filtered.subList(first, Math.min(first + CONTENT_SIZE, filtered.size())),
                state.pageIndex(), pageCount, filtered.size(), overview.ready(), overview.failed());
    }
}
