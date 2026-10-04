package de.htwsaar.stl.adventara.achievement.infrastructure.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import de.htwsaar.stl.adventara.achievement.domain.requirement.AchievementRequirementProvider;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Current level of one SkillType; derived from the synchronized skill state. */
@Component
@RequiredArgsConstructor
public class SkillLevelProvider implements AchievementRequirementProvider {
    private final SkillCache skills;
    @Override public AchievementRequirementType getSupportedType() { return AchievementRequirementType.SKILL_LEVEL; }
    @Override public int getProgress(UUID player, AchievementRequirement requirement) {
        return skills.getSkill(player, SkillType.valueOf(requirement.getTarget())).map(Skill::getAbilityLevel).orElse(0);
    }
}
