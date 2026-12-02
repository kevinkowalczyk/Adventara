package io.github.kevinkowalczyk.adventara.achievement.domain.events;

import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.time.Instant;
import java.util.UUID;

/** Published only by the first transition, never by loading or reading stored unlocks. */
public record AchievementUnlockedEvent(UUID player, String achievementId, Instant unlockedAt)
        implements DomainEvent {}
