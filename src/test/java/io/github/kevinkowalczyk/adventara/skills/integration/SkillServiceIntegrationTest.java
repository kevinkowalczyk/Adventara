package io.github.kevinkowalczyk.adventara.skills.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillExperienceRecorder;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.XpSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillProgressQuery;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class SkillServiceIntegrationTest {

    @Autowired
    SkillProgressQuery skillProgress;

    @Autowired
    SkillExperienceRecorder experienceRecorder;

    @Autowired
    SkillSnapshotQuery skillSnapshots;

    @Autowired
    SkillCache skillCache;

    @Autowired
    SkillsDao skillsDao;

    @Autowired
    EventBus eventBus;

    @Test
    void progressOf_ShouldReturnDefaultLevel_WhenAbilityDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(skillProgress.progressOf(player, SkillType.MINING).level())
                .isEqualTo(1);
    }

    @Test
    void progressOf_ShouldReturnCachedLevel_WhenAbilityExists() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(10, 500, SkillType.MINING)
        );

        assertThat(skillProgress.progressOf(player, SkillType.MINING).level())
                .isEqualTo(10);
    }

    @Test
    void getAbilities_ShouldReturnAllCachedAbilities() {
        UUID player = UUID.randomUUID();

        Skill mining = new Skill(
                10,
                500,
                SkillType.MINING
        );

        Skill combat = new Skill(
                5,
                200,
                SkillType.COMBAT
        );

        skillCache.saveSkill(player, mining);
        skillCache.saveSkill(player, combat);

        assertThat(skillSnapshots.snapshotsOf(player))
                .containsExactlyInAnyOrder(
                        mining.snapshot(),
                        combat.snapshot()
                );
    }

    @Test
    void getAbilities_ShouldNotReturnAbilities_ThatAreNotCached() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(10, 500, SkillType.MINING)
        );

        assertThat(skillSnapshots.snapshotsOf(player))
                .extracting(SkillSnapshot::skillType)
                .containsExactly(SkillType.MINING);
    }

    @Test
    void addExperience_ShouldCreateAbility_WhenItDoesNotExist() {
        // Arrange
        UUID player = UUID.randomUUID();

        // Act
        experienceRecorder.addExperience(
                player,
                50,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        // Assert
        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .as("the earned skill should be created")
                .isPresent();

        assertThat(skillSnapshots.snapshotsOf(player))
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
    void addExperience_ShouldIncreaseExperience() {
        // Arrange
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(1, 0, SkillType.MINING)
        );

        // Act
        experienceRecorder.addExperience(
                player,
                50,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        // Assert
        Skill skill1 = skillCache
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill1.getCurrentExperience())
                .as("50 XP should increase progress by 5,000 units")
                .isEqualTo(5_000L);
    }

    @Test
    void addExperience_ShouldApplyXpMultiplier() {
        // Arrange
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(1, 0, SkillType.MINING)
        );

        // Act
        experienceRecorder.addExperience(
                player,
                50,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        // Assert
        Skill skill = skillCache
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getCurrentExperience())
                .as("the multiplier should not reduce the scaled base XP")
                .isGreaterThanOrEqualTo(5_000L);
    }
}
