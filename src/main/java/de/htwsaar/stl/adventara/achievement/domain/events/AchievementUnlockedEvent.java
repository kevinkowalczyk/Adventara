package de.htwsaar.stl.adventara.achievement.domain.events;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.time.Instant;
import java.util.UUID;

/** Published only by the first transition, never by loading or reading stored unlocks. */
public record AchievementUnlockedEvent(UUID player, String achievementId, Instant unlockedAt)
        implements DomainEvent {}
