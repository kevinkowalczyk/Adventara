package io.github.kevinkowalczyk.adventara.achievement.application.model;

import java.util.List;

public record AchievementOverview(boolean ready, boolean failed, List<AchievementEntry> entries) {
    public AchievementOverview(boolean ready, List<AchievementEntry> entries) {
        this(ready, false, entries);
    }

    public AchievementOverview {
        entries = List.copyOf(entries);
    }
}
