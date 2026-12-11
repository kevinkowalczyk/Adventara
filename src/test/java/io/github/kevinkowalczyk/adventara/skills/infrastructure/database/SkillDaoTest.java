package io.github.kevinkowalczyk.adventara.skills.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** Reference DAO test: real SQLite, a fresh database per test, no Spring. See docs/testing.md. */
class SkillDaoTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final SkillsDao skillsDao = new SkillsDaoJooqImpl(
            database.dsl(), new PlayerRepositoryJooqImpl(database.dsl()));
    private final UUID player = UUID.randomUUID();
    private final UUID otherPlayer = UUID.randomUUID();

    @Nested
    class SaveSkills {

        @Test
        void storesEverySkillOfThePlayer() {
            // Arrange
            SkillSnapshot combat = new SkillSnapshot(5, 120, SkillType.COMBAT);
            SkillSnapshot mining = new SkillSnapshot(3, 80, SkillType.MINING);

            // Act
            skillsDao.saveSkills(player, Set.of(combat, mining));

            // Assert
            Map<SkillType, Skill> skills = skillsDao.getSkills(player).skills();
            assertThat(skills).containsOnlyKeys(SkillType.COMBAT, SkillType.MINING);
            assertThat(skills.get(SkillType.COMBAT).snapshot()).isEqualTo(combat);
            assertThat(skills.get(SkillType.MINING).snapshot()).isEqualTo(mining);
        }

        @Test
        void writesNothingForAnEmptySet() {
            // Act
            skillsDao.saveSkills(player, Set.of());

            // Assert
            assertThat(skillsDao.getSkills(player).skills()).isEmpty();
            assertThat(database.count("players")).isZero();
        }

        @Test
        void preservesExperienceBeyondTheIntegerRange() {
            // Arrange
            long scaledExperience = (long) Integer.MAX_VALUE + 125;
            SkillSnapshot snapshot = new SkillSnapshot(3, scaledExperience, SkillType.MINING);

            // Act
            skillsDao.saveSkills(player, Set.of(snapshot));

            // Assert
            assertThat(skillsDao.getSkill(player, SkillType.MINING).orElseThrow().getCurrentExperience())
                    .as("scaled XP above the 32-bit range should survive a database round trip")
                    .isEqualTo(scaledExperience);
        }

        @Test
        void updatesAnExistingSkill() {
            // Arrange
            skillsDao.saveSkills(player, Set.of(new SkillSnapshot(5, 120, SkillType.COMBAT)));
            SkillSnapshot updated = new SkillSnapshot(8, 750, SkillType.COMBAT);

            // Act
            skillsDao.saveSkills(player, Set.of(updated));

            // Assert
            assertThat(skillsDao.getSkill(player, SkillType.COMBAT))
                    .map(Skill::snapshot)
                    .contains(updated);
        }

        @Test
        void leavesSkillsThatAreNotInTheSetUnchanged() {
            // Arrange
            SkillSnapshot mining = new SkillSnapshot(3, 80, SkillType.MINING);
            skillsDao.saveSkills(player, Set.of(new SkillSnapshot(5, 120, SkillType.COMBAT), mining));
            SkillSnapshot updatedCombat = new SkillSnapshot(8, 750, SkillType.COMBAT);

            // Act
            skillsDao.saveSkills(player, Set.of(updatedCombat));

            // Assert
            Map<SkillType, Skill> skills = skillsDao.getSkills(player).skills();
            assertThat(skills).hasSize(2);
            assertThat(skills.get(SkillType.COMBAT).snapshot()).isEqualTo(updatedCombat);
            assertThat(skills.get(SkillType.MINING).snapshot()).isEqualTo(mining);
        }

        @Test
        void keepsTheSameSkillOfDifferentPlayersApart() {
            // Arrange
            SkillSnapshot playerSkill = new SkillSnapshot(5, 120, SkillType.COMBAT);
            SkillSnapshot otherPlayerSkill = new SkillSnapshot(10, 500, SkillType.COMBAT);

            // Act
            skillsDao.saveSkills(player, Set.of(playerSkill));
            skillsDao.saveSkills(otherPlayer, Set.of(otherPlayerSkill));

            // Assert
            assertThat(skillsDao.getSkill(player, SkillType.COMBAT)).map(Skill::snapshot).contains(playerSkill);
            assertThat(skillsDao.getSkill(otherPlayer, SkillType.COMBAT))
                    .map(Skill::snapshot)
                    .contains(otherPlayerSkill);
        }
    }

    @Nested
    class GetSkills {

        @Test
        void returnsAnEmptyMapForAPlayerWithoutSkills() {
            // Act
            Map<SkillType, Skill> skills = skillsDao.getSkills(player).skills();

            // Assert
            assertThat(skills).isEmpty();
            assertThat(database.count("players")).isZero();
        }

        @Test
        void returnsOnlyTheSkillsOfTheRequestedPlayer() {
            // Arrange
            SkillSnapshot playerSkill = new SkillSnapshot(5, 120, SkillType.COMBAT);
            skillsDao.saveSkills(player, Set.of(playerSkill));
            skillsDao.saveSkills(otherPlayer, Set.of(new SkillSnapshot(10, 500, SkillType.MINING)));

            // Act
            Map<SkillType, Skill> skills = skillsDao.getSkills(player).skills();

            // Assert
            assertThat(skills).containsOnlyKeys(SkillType.COMBAT);
            assertThat(skills.get(SkillType.COMBAT).snapshot()).isEqualTo(playerSkill);
        }
    }

    @Nested
    class GetSkill {

        @Test
        void returnsAStoredSkill() {
            // Arrange
            SkillSnapshot expected = new SkillSnapshot(5, 120, SkillType.COMBAT);
            skillsDao.saveSkills(player, Set.of(expected));

            // Act
            Optional<Skill> skill = skillsDao.getSkill(player, SkillType.COMBAT);

            // Assert
            assertThat(skill).map(Skill::snapshot).contains(expected);
        }

        @Test
        void isEmptyWhenTheSkillWasNeverStored() {
            // Act
            Optional<Skill> skill = skillsDao.getSkill(player, SkillType.COMBAT);

            // Assert
            assertThat(skill).isEmpty();
        }

        @Test
        void isEmptyWhenOnlyAnotherPlayerHasTheSkill() {
            // Arrange
            skillsDao.saveSkills(otherPlayer, Set.of(new SkillSnapshot(5, 120, SkillType.COMBAT)));

            // Act
            Optional<Skill> skill = skillsDao.getSkill(player, SkillType.COMBAT);

            // Assert
            assertThat(skill).isEmpty();
        }
    }
}
