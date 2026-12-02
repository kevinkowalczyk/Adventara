package io.github.kevinkowalczyk.adventara.achievement.domain.events;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.UUID;

/** Signals that a displayed achievement may need a refreshed snapshot. */
public record AchievementProgressChangedEvent(UUID player, String achievementId)
        implements DomainEvent {}
