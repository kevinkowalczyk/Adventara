package io.github.kevinkowalczyk.adventara.skills.application.model;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Objects;

/**
 * Immutable view of one skill's progress.
 *
 * @param skillType skill the progress belongs to
 * @param level current ability level
 * @param experience stored experience units within the current level
 * @param experienceToNextLevel stored experience units required to complete the current level
 */
public record SkillProgress(
        SkillType skillType,
        int level,
        long experience,
        long experienceToNextLevel
) {
    public SkillProgress {
        Objects.requireNonNull(skillType, "skillType");
    }
}
