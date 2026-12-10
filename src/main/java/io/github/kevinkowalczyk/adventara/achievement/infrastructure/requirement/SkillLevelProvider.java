package io.github.kevinkowalczyk.adventara.achievement.infrastructure.requirement;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementRequirementProvider;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillLevelQuery;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Reads the current level of one skill through {@link SkillLevelQuery}.
 *
 * <p>The required {@code AchievementTarget.Skill} selects the skill. Progress is measured
 * in levels, with zero for an absent skill; aggregate targets are unsupported. Values are
 * derived from existing skill state rather than counted as actions or persisted again as
 * achievement statistics.
 */
@Component
@RequiredArgsConstructor
public class SkillLevelProvider implements AchievementRequirementProvider {
    private final SkillLevelQuery skills;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.SKILL_LEVEL;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        if (!(key.target() instanceof AchievementTarget.Skill skill)) {
            throw new IllegalArgumentException("Not a skill measurement: " + key);
        }
        return skills.levelOf(playerId, skill.value());
    }
}
