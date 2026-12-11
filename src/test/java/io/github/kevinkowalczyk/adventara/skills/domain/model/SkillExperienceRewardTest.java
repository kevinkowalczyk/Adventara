package io.github.kevinkowalczyk.adventara.skills.domain.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SkillExperienceRewardTest {

    @Nested
    class Constructor {

        @Test
        void retainsSkillAndPositiveExperience() {
            // Act
            SkillExperienceReward reward = new SkillExperienceReward(SkillType.MINING, 10);

            // Assert
            assertThat(reward.skillType()).isEqualTo(SkillType.MINING);
            assertThat(reward.xp()).isEqualTo(10);
        }

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void rejectsNonPositiveExperience(int xp) {
            // Act & Assert
            assertThatIllegalArgumentException()
                    .isThrownBy(() -> new SkillExperienceReward(SkillType.MINING, xp));
        }

        @Test
        void rejectsMissingSkill() {
            // Act & Assert
            assertThatNullPointerException()
                    .isThrownBy(() -> new SkillExperienceReward(null, 1));
        }
    }
}
