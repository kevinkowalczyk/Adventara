package de.htwsaar.stl.adventara.achievement.domain.events;

import java.time.Instant;
import java.util.UUID;

/** Published only by the first transition, never by loading or reading stored unlocks. */
public record AchievementUnlockedEvent(UUID player, String achievementId, Instant unlockedAt) {}
