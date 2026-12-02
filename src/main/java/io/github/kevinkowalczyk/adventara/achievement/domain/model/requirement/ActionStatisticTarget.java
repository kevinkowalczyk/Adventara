package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

/** Targets permitted in persisted action counters. */
public sealed interface ActionStatisticTarget extends AchievementTarget
        permits AchievementTarget.All, AchievementTarget.Block,
                AchievementTarget.BlockTag, AchievementTarget.Entity {
}
