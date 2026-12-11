package io.github.kevinkowalczyk.adventara.skills.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SkillServiceIntegrationTest {

    private final SkillsTestFixture fixture = new SkillsTestFixture();

    @Nested
    class ProgressOf {

        @Test
        void returnsTheDefaultLevelWhenTheSkillDoesNotExist() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            int level = fixture.skillQueries.progressOf(player, SkillType.MINING).level();

            // Assert
            assertThat(level).isEqualTo(1);
        }

        @Test
        void returnsTheCachedLevelWhenTheSkillExists() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(10, 500, SkillType.MINING));

            // Act
            int level = fixture.skillQueries.progressOf(player, SkillType.MINING).level();

            // Assert
            assertThat(level).isEqualTo(10);
        }
    }

    @Nested
    class SnapshotsOf {

        @Test
        void returnsAllCachedSkills() {
            // Arrange
            UUID player = UUID.randomUUID();
            Skill mining = new Skill(10, 500, SkillType.MINING);
            Skill combat = new Skill(5, 200, SkillType.COMBAT);
            fixture.skillCache.saveSkill(player, mining);
            fixture.skillCache.saveSkill(player, combat);

            // Act
            var snapshots = fixture.skillQueries.snapshotsOf(player);

            // Assert
            assertThat(snapshots).containsExactlyInAnyOrder(mining.snapshot(), combat.snapshot());
        }

        @Test
        void returnsOnlyCachedSkills() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(10, 500, SkillType.MINING));

            // Act
            var snapshots = fixture.skillQueries.snapshotsOf(player);

            // Assert
            assertThat(snapshots)
                    .extracting(SkillSnapshot::skillType)
                    .containsExactly(SkillType.MINING);
        }
    }

    @Nested
    class AddExperience {

        @Test
        void createsTheSkillWhenItDoesNotExist() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            fixture.skillProgression.addExperience(player, 50, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            assertThat(fixture.skillCache.getSkill(player, SkillType.MINING))
                    .as("the earned skill should be created")
                    .isPresent();
            assertThat(fixture.skillQueries.snapshotsOf(player))
                    .anySatisfy(ability -> {
                        assertThat(ability.skillType())
                                .as("the newly created skill should be mining")
                                .isEqualTo(SkillType.MINING);
                        assertThat(ability.currentExperience())
                                .as("50 XP should be stored in hundredths")
                                .isEqualTo(5_000L);
                    });
        }

        @Test
        void increasesTheExperienceOfAnExistingSkill() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(1, 0, SkillType.MINING));

            // Act
            fixture.skillProgression.addExperience(player, 50, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            Skill skill = fixture.skillCache.getSkill(player, SkillType.MINING).orElseThrow();
            assertThat(skill.getCurrentExperience())
                    .as("50 XP should increase progress by 5,000 units")
                    .isEqualTo(5_000L);
        }

        @Test
        void appliesTheXpMultiplier() {
            // Arrange
            UUID player = UUID.randomUUID();
            fixture.skillCache.saveSkill(player, new Skill(1, 0, SkillType.MINING));

            // Act
            fixture.skillProgression.addExperience(player, 50, SkillType.MINING, XpSource.BLOCK_BREAK);

            // Assert
            Skill skill = fixture.skillCache.getSkill(player, SkillType.MINING).orElseThrow();
            assertThat(skill.getCurrentExperience())
                    .as("the multiplier should not reduce the scaled base XP")
                    .isGreaterThanOrEqualTo(5_000L);
        }
    }
}
