package de.htwsaar.stl.adventara.achievement.domain.model;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.ActionStatisticType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Test;

class AchievementTypedTargetsTest {
    @Test
    void requirement_ShouldRejectTargetFromAnotherSource() {
        assertThatThrownBy(() -> new AchievementRequirement(
                AchievementRequirementType.BLOCK_BROKEN,
                new AchievementTarget.Skill(SkillType.MINING), 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statistic_ShouldRejectEntityTargetForBlockCounter() {
        assertThatThrownBy(() -> new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Entity(QuestTargetType.GOBLIN)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blockTarget_ShouldRejectEntityEnumeration() {
        assertThatThrownBy(() -> new AchievementTarget.Block(QuestTargetType.GOBLIN))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
