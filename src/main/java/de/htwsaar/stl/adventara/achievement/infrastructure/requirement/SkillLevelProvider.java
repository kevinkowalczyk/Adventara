package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Current level of one SkillType; derived from the synchronized skill state. */
@Component
@RequiredArgsConstructor
public class SkillLevelProvider implements AchievementRequirementProvider {
    private final SkillCache skills;

    @Override
    public AchievementRequirementType getSupportedType() {
        return AchievementRequirementType.SKILL_LEVEL;
    }

    @Override
    public int getProgress(UUID playerId, AchievementRequirement requirement) {
        return skills.getSkill(playerId,
                ((AchievementTarget.Skill) requirement.getTarget()).value())
                .map(Skill::getAbilityLevel)
                .orElse(0);
    }
}
