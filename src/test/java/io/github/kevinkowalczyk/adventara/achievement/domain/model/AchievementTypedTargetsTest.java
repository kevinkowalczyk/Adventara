package io.github.kevinkowalczyk.adventara.achievement.domain.model;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.ActionStatisticType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.junit.jupiter.api.Test;

class AchievementTypedTargetsTest {
    @Test
    void measurement_ShouldRejectTargetFromAnotherSource() {
        assertThatThrownBy(() -> new AchievementProgressKey(
                AchievementRequirementType.BLOCK_BROKEN,
                new AchievementTarget.Skill(SkillType.MINING)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void statistic_ShouldRejectEntityTargetForBlockCounter() {
        assertThatThrownBy(() -> new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                new AchievementTarget.Entity(EnemyKey.minecraft("zombie"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void blockTarget_ShouldRejectEntityEnumeration() {
        assertThatThrownBy(() -> new AchievementTarget.Block(new BlockKey("GOBLIN")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
