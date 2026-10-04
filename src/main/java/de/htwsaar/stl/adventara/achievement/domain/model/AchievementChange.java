package de.htwsaar.stl.adventara.achievement.domain.model;

/** Immutable buffered input: derived sources are re-read; valid actions increment a statistic. */
public record AchievementChange(AchievementRequirementType type, String target, boolean increment) {}
