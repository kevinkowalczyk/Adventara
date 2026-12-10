package io.github.kevinkowalczyk.adventara.skills.infrastructure.database;

import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class SkillDaoTest extends DatabaseIntegrationTest {

    @Autowired
    private SkillsDao skillsDao;

    @Test
    void saveAndLoad_ShouldPreserveExperienceBeyondIntegerRange() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        long scaledExperience = (long) Integer.MAX_VALUE + 125;
        SkillSnapshot snapshot = new SkillSnapshot(3, scaledExperience, SkillType.MINING);

        // Act
        skillsDao.saveSkills(playerId, Set.of(snapshot));
        Skill loadedSkill = skillsDao.getSkill(playerId, SkillType.MINING).orElseThrow();

        // Assert
        assertThat(loadedSkill.getCurrentExperience())
                .as("scaled XP above the 32-bit range should survive a database round trip")
                .isEqualTo(scaledExperience);
    }

    @Test
    public void savingAbilities_ThatAreNotEmpty_ShouldSave() {
        UUID player = UUID.randomUUID();

        SkillSnapshot combat = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
        );

        SkillSnapshot mining = new SkillSnapshot(
                3,
                80,
                SkillType.MINING
        );

        skillsDao.saveSkills(
                player,
                Set.of(combat, mining)
        );

        Map<SkillType, Skill> result =
                skillsDao.getSkills(player).skills();

        assertThat(result)
                .hasSize(2)
                .containsKeys(
                        SkillType.COMBAT,
                        SkillType.MINING
                );

        assertThat(result.get(SkillType.COMBAT).snapshot())
                .isEqualTo(combat);

        assertThat(result.get(SkillType.MINING).snapshot())
                .isEqualTo(mining);
    }

    @Test
    public void savingAbilities_ThatAreEmpty_ShouldNotSave() {
        UUID player = UUID.randomUUID();

        skillsDao.saveSkills(
                player,
                Set.of()
        );

        assertThat(skillsDao.getSkills(player).skills())
                .isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    public void gettingAbilities_WhenPlayerHasNoAbilities_ShouldReturnEmptyMap() {
        UUID player = UUID.randomUUID();

        assertThat(skillsDao.getSkills(player).skills())
                .isEmpty();
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }

    @Test
    public void gettingAbility_WhenAbilityExists_ShouldReturnAbility() {
        UUID player = UUID.randomUUID();

        SkillSnapshot expected = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
        );

        skillsDao.saveSkills(
                player,
                Set.of(expected)
        );

        Optional<Skill> result =
                skillsDao.getSkill(
                        player,
                        SkillType.COMBAT
                );

        assertThat(result)
                .isPresent()
                .get()
                .extracting(Skill::snapshot)
                .isEqualTo(expected);
    }

    @Test
    public void gettingAbility_WhenAbilityDoesNotExist_ShouldReturnEmpty() {
        UUID player = UUID.randomUUID();

        assertThat(
                skillsDao.getSkill(
                        player,
                        SkillType.COMBAT
                )
        ).isEmpty();
    }

    @Test
    public void gettingAbility_WhenAbilityExistsForAnotherPlayer_ShouldReturnEmpty() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        SkillSnapshot skill = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
        );

        skillsDao.saveSkills(
                otherPlayer,
                Set.of(skill)
        );

        assertThat(
                skillsDao.getSkill(
                        player,
                        SkillType.COMBAT
                )
        ).isEmpty();
    }

    @Test
    public void gettingAbilities_ShouldOnlyReturnAbilitiesOfRequestedPlayer() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        SkillSnapshot playerSkill = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
        );

        SkillSnapshot otherPlayerSkill = new SkillSnapshot(
                10,
                500,
                SkillType.MINING
                );

        skillsDao.saveSkills(
                player,
                Set.of(playerSkill)
        );

        skillsDao.saveSkills(
                otherPlayer,
                Set.of(otherPlayerSkill)
        );

        Map<SkillType, Skill> result =
                skillsDao.getSkills(player).skills();

        assertThat(result)
                .hasSize(1)
                .containsKey(SkillType.COMBAT)
                .doesNotContainKey(SkillType.MINING);

        assertThat(result.get(SkillType.COMBAT).snapshot())
                .isEqualTo(playerSkill);
    }

    @Test
    public void savingAbility_WhenItAlreadyExists_ShouldUpdateIt() {
        UUID player = UUID.randomUUID();

        SkillSnapshot initial = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
                );

        SkillSnapshot updated = new SkillSnapshot(
                8,
                750,
                SkillType.COMBAT
                );

        skillsDao.saveSkills(
                player,
                Set.of(initial)
        );

        skillsDao.saveSkills(
                player,
                Set.of(updated)
        );

        assertThat(
                skillsDao.getSkill(
                        player,
                        SkillType.COMBAT
                )
        )
                .isPresent()
                .get()
                .extracting(Skill::snapshot)
                .isEqualTo(updated);
    }

    @Test
    public void savingAbilities_ShouldUpdateOnlyMatchingAbilities() {
        UUID player = UUID.randomUUID();

        SkillSnapshot combat = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
        );

        SkillSnapshot mining = new SkillSnapshot(
                3,
                80,
                SkillType.MINING
        );

        skillsDao.saveSkills(
                player,
                Set.of(combat, mining)
        );

        SkillSnapshot updatedCombat = new SkillSnapshot(
                8,
                750,
                SkillType.COMBAT
        );

        skillsDao.saveSkills(
                player,
                Set.of(updatedCombat)
        );

        Map<SkillType, Skill> result =
                skillsDao.getSkills(player).skills();

        assertThat(result)
                .hasSize(2);

        assertThat(result.get(SkillType.COMBAT).snapshot())
                .isEqualTo(updatedCombat);

        assertThat(result.get(SkillType.MINING).snapshot())
                .isEqualTo(mining);
    }

    @Test
    public void savingAbilities_ForDifferentPlayers_ShouldNotOverwriteEachOther() {
        UUID player = UUID.randomUUID();
        UUID otherPlayer = UUID.randomUUID();

        SkillSnapshot playerSkill = new SkillSnapshot(
                5,
                120,
                SkillType.COMBAT
                );

        SkillSnapshot otherPlayerSkill = new SkillSnapshot(
                10,
                500,
                SkillType.COMBAT
        );

        skillsDao.saveSkills(
                player,
                Set.of(playerSkill)
        );

        skillsDao.saveSkills(
                otherPlayer,
                Set.of(otherPlayerSkill)
        );

        assertThat(
                skillsDao.getSkill(
                        player,
                        SkillType.COMBAT
                )
        )
                .isPresent()
                .get()
                .extracting(Skill::snapshot)
                .isEqualTo(playerSkill);

        assertThat(
                skillsDao.getSkill(
                        otherPlayer,
                        SkillType.COMBAT
                )
        )
                .isPresent()
                .get()
                .extracting(Skill::snapshot)
                .isEqualTo(otherPlayerSkill);
    }
}
