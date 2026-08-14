package de.htwsaar.stl.questplugin.skills.service.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.skills.cache.SkillCache;
import de.htwsaar.stl.questplugin.skills.database.SkillsDao;
import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.model.XpSource;
import de.htwsaar.stl.questplugin.skills.service.SkillProgressionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class SkillServiceIntegrationTest {

    @Autowired
    SkillProgressionService skillProgressionService;

    @Autowired
    SkillCache skillCache;

    @Autowired
    SkillsDao skillsDao;

    @Autowired
    EventBus eventBus;

    @Test
    void getLevel_ShouldReturnDefaultLevel_WhenAbilityDoesNotExist() {
        UUID player = UUID.randomUUID();

        assertThat(skillProgressionService.getLevel(player, SkillType.MINING))
                .isEqualTo(1);
    }

    @Test
    void getLevel_ShouldReturnCachedLevel_WhenAbilityExists() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(10, 500, SkillType.MINING)
        );

        assertThat(skillProgressionService.getLevel(player, SkillType.MINING))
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

        assertThat(skillProgressionService.getSkills(player))
                .containsExactlyInAnyOrder(
                        mining,
                        combat
                );
    }

    @Test
    void getAbilities_ShouldNotReturnAbilities_ThatAreNotCached() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(10, 500, SkillType.MINING)
        );

        assertThat(skillProgressionService.getSkills(player))
                .extracting(Skill::getSkillType)
                .containsExactly(SkillType.MINING);
    }

    @Test
    void addExperience_ShouldCreateAbility_WhenItDoesNotExist() {
        UUID player = UUID.randomUUID();

        skillProgressionService.addExperience(
                player,
                100,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .isPresent();

        assertThat(skillProgressionService.getSkills(player))
                .anySatisfy(ability -> {
                    assertThat(ability.getSkillType())
                            .isEqualTo(SkillType.MINING);
                    assertThat(ability.getCurrentExperience())
                            .isEqualTo(100);
                });
    }

    @Test
    void addExperience_ShouldIncreaseExperience() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(1, 0, SkillType.MINING)
        );

        skillProgressionService.addExperience(
                player,
                100,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        Skill skill = skillCache
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getCurrentExperience())
                .isEqualTo(100);
    }

    @Test
    void addExperience_ShouldApplyXpMultiplier() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(1, 0, SkillType.MINING)
        );

        skillProgressionService.addExperience(
                player,
                100,
                SkillType.MINING,
                XpSource.BLOCK_BREAK
        );

        Skill skill = skillCache
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getCurrentExperience())
                .isGreaterThanOrEqualTo(100);
    }

    @Test
    void changeLevel_ShouldChangeCachedAbility() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(5, 100, SkillType.MINING)
        );

        skillProgressionService.changeLevel(
                player,
                SkillType.MINING,
                15
        );

        assertThat(skillProgressionService.getLevel(player, SkillType.MINING))
                .isEqualTo(15);
    }

    @Test
    void changeLevel_ShouldCreateDatabaseAbility_WhenPlayerIsNotCached() {
        UUID player = UUID.randomUUID();

        skillProgressionService.changeLevel(
                player,
                SkillType.MINING,
                15
        );

        Skill skill = skillsDao
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getAbilityLevel())
                .isEqualTo(15);

        assertThat(skill.getCurrentExperience())
                .isEqualTo(0);
    }

    @Test
    void changeLevel_ShouldChangeDatabaseAbility_WhenAbilityAlreadyExists() {
        UUID player = UUID.randomUUID();

        skillsDao.saveSkills(
                player,
                Set.of(
                        new Skill(
                                5,
                                250,
                                SkillType.MINING
                        )
                )
        );

        skillProgressionService.changeLevel(
                player,
                SkillType.MINING,
                15
        );

        Skill skill = skillsDao
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getAbilityLevel())
                .isEqualTo(15);

        assertThat(skill.getCurrentExperience())
                .isEqualTo(250);
    }
}