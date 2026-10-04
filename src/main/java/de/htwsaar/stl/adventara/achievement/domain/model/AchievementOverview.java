package de.htwsaar.stl.adventara.achievement.domain.model;

import java.util.List;

public record AchievementOverview(boolean ready, List<AchievementEntry> entries) {
    public AchievementOverview { entries = List.copyOf(entries); }
}
