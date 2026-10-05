package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Reads the current level of one skill from {@link SkillCache}.
 *
 * <p>The required {@code AchievementTarget.Skill} selects the skill. Progress is measured
 * in levels, with zero for an absent skill; aggregate targets are unsupported. Values are
 * derived from existing skill state rather than counted as actions or persisted again as
 * achievement statistics.
 */
@Component
@RequiredArgsConstructor
public class SkillLevelProvider implements AchievementRequirementProvider {
    private final SkillCache skills;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.SKILL_LEVEL;
    }

    @Override
    public int getProgress(UUID playerId, AchievementProgressKey key) {
        if (!(key.target() instanceof AchievementTarget.Skill skill)) {
            throw new IllegalArgumentException("Not a skill measurement: " + key);
        }
        return skills.getSkill(playerId, skill.value())
                .map(Skill::getAbilityLevel)
                .orElse(0);
    }
}
