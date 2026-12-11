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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementTypedTargetsTest {

    @Nested
    class Measurement {

        @Test
        void rejectsTargetFromAnotherSource() {
            // Act & Assert
            assertThatThrownBy(() -> new AchievementProgressKey(
                    AchievementRequirementType.BLOCK_BROKEN,
                    new AchievementTarget.Skill(SkillType.MINING)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class Statistic {

        @Test
        void rejectsEntityTargetForBlockCounter() {
            // Act & Assert
            assertThatThrownBy(() -> new AchievementStatisticKey(ActionStatisticType.BLOCK_BROKEN,
                    new AchievementTarget.Entity(EnemyKey.minecraft("zombie"))))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class BlockTarget {

        @Test
        void rejectsEntityEnumeration() {
            // Act & Assert
            assertThatThrownBy(() -> new AchievementTarget.Block(new BlockKey("GOBLIN")))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
