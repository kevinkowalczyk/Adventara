package de.htwsaar.stl.adventara.achievement.domain.events;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.UUID;

/** Signals that a displayed achievement may need a refreshed snapshot. */
public record AchievementProgressChangedEvent(UUID player, String achievementId)
        implements DomainEvent {}
