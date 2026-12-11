package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataIntegrationTestConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.ActiveProfiles;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("player-data-persistence-test")
@ContextConfiguration(classes = PlayerDataIntegrationTestConfig.class)
class SkillPersistenceServiceTest extends DatabaseIntegrationTest {

    @Autowired
    SkillPersistenceService skillPersistenceService;

    @Autowired
    SkillsDao skillsDao;

    @Autowired
    SkillCache skillCache;

    @Autowired
    PlayerDataCache playerDataCache;

    @BeforeEach
    void clearCaches() {
        skillCache.getAllCached().forEach(snapshot -> skillCache.remove(snapshot.player()));
        playerDataCache.clear();
    }

    @Test
    void loadPlayer_ShouldLoadAbilitiesIntoCache() {
        UUID player = UUID.randomUUID();

        skillsDao.saveSkills(
                player,
                Set.of(
                        new SkillSnapshot(
                                10,
                                500,
                                SkillType.MINING
                        ),
                        new SkillSnapshot(
                                5,
                                200,
                                SkillType.COMBAT
                        )
                )
        );

        skillPersistenceService.loadPlayer(player).join();

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(10);
                    assertThat(ability.getCurrentExperience()).isEqualTo(500);
                });

        assertThat(skillCache.getSkill(player, SkillType.COMBAT))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(5);
                    assertThat(ability.getCurrentExperience()).isEqualTo(200);
                });
    }

    @Test
    void loadPlayer_ShouldReplaceExistingCachedAbilities() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(
                        20,
                        1000,
                        SkillType.MINING
                )
        );

        skillsDao.saveSkills(
                player,
                Set.of(
                        new SkillSnapshot(
                                5,
                                250,
                                SkillType.MINING
                        )
                )
        );

        skillPersistenceService.loadPlayer(player).join();

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .isPresent()
                .get()
                .satisfies(ability -> {
                    assertThat(ability.getAbilityLevel()).isEqualTo(5);
                    assertThat(ability.getCurrentExperience()).isEqualTo(250);
                });
    }

    @Test
    void removePlayerAndSave_ShouldSaveCachedAbilities() {
        UUID player = UUID.randomUUID();

        skillCache.saveSkill(
                player,
                new Skill(
                        10,
                        500,
                        SkillType.MINING
                )
        );

        skillPersistenceService.savePlayer(player);
        skillPersistenceService.unloadPlayer(player);

        assertThat(skillCache.getSkill(player, SkillType.MINING))
                .isEmpty();

        Skill skill = skillsDao
                .getSkill(player, SkillType.MINING)
                .orElseThrow();

        assertThat(skill.getAbilityLevel())
                .isEqualTo(10);

        assertThat(skill.getCurrentExperience())
                .isEqualTo(500);
    }

    @Test
    void removePlayerAndSave_ShouldDoNothing_WhenPlayerIsNotCached() {
        UUID player = UUID.randomUUID();

        skillPersistenceService.savePlayer(player);
        skillPersistenceService.unloadPlayer(player);

        assertThat(skillCache.getAllCached())
                .extracting(PlayerSkills::player)
                .doesNotContain(player);

        assertThat(skillsDao.getSkills(player).skills())
                .isEmpty();
    }

    @Test
    void saveAll_ShouldSaveAllCachedPlayers() {
        UUID playerOne = UUID.randomUUID();
        UUID playerTwo = UUID.randomUUID();

        skillCache.saveSkill(
                playerOne,
                new Skill(
                        10,
                        500,
                        SkillType.MINING
                )
        );

        skillCache.saveSkill(
                playerTwo,
                new Skill(
                        20,
                        1000,
                        SkillType.COMBAT
                )
        );

        skillPersistenceService.saveAll();

        assertThat(
                skillsDao.getSkill(
                        playerOne,
                        SkillType.MINING
                )
        ).isPresent();

        assertThat(
                skillsDao.getSkill(
                        playerTwo,
                        SkillType.COMBAT
                )
        ).isPresent();

        assertThat(
                skillsDao.getSkill(
                        playerOne,
                        SkillType.MINING
                ).orElseThrow().getAbilityLevel()
        ).isEqualTo(10);

        assertThat(
                skillsDao.getSkill(
                        playerTwo,
                        SkillType.COMBAT
                ).orElseThrow().getAbilityLevel()
        ).isEqualTo(20);
    }
}
