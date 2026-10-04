package de.htwsaar.stl.adventara.achievement.domain.events;

import java.util.UUID;

/** Signals that a displayed achievement may need a refreshed snapshot. */
public record AchievementProgressChangedEvent(UUID player, String achievementId) {}
