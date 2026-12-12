package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerRepositoryJooqImpl;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Set;
import java.util.UUID;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Reference integration test: the real persistence service, cache and DAO wired by hand against a
 * fresh in-memory database per test, no Spring. See docs/testing.md.
 */
class SkillPersistenceServiceTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final SkillsDao skillsDao = new SkillsDaoJooqImpl(
            database.dsl(), new PlayerRepositoryJooqImpl(database.dsl()));
    private final DatabaseWorker worker = DatabaseWorkers.inline();
    private final SkillCache skillCache = new SkillCache(new PlayerDataCache());
    private final SkillPersistenceService service = new SkillPersistenceService(
            skillCache, skillsDao, new DatabaseTransactions(database.dsl(), worker), worker);

    private final UUID player = UUID.randomUUID();

    @Nested
    class LoadPlayer {

        @Test
        void loadsStoredSkillsIntoTheCache() {
            // Arrange
            skillsDao.saveSkills(player, Set.of(
                    new SkillSnapshot(10, 500, SkillType.MINING),
                    new SkillSnapshot(5, 200, SkillType.COMBAT)));

            // Act
            service.prepareLoad(player).join().apply();

            // Assert
            assertThat(skillCache.getSkill(player, SkillType.MINING)).map(Skill::snapshot)
                    .contains(new SkillSnapshot(10, 500, SkillType.MINING));
            assertThat(skillCache.getSkill(player, SkillType.COMBAT)).map(Skill::snapshot)
                    .contains(new SkillSnapshot(5, 200, SkillType.COMBAT));
        }

        @Test
        void replacesSkillsThatWereAlreadyCached() {
            // Arrange
            skillCache.saveSkill(player, new Skill(20, 1000, SkillType.MINING));
            skillsDao.saveSkills(player, Set.of(new SkillSnapshot(5, 250, SkillType.MINING)));

            // Act
            service.prepareLoad(player).join().apply();

            // Assert
            assertThat(skillCache.getSkill(player, SkillType.MINING)).map(Skill::snapshot)
                    .contains(new SkillSnapshot(5, 250, SkillType.MINING));
        }
    }

    @Nested
    class SaveAndUnloadPlayer {

        @Test
        void storesTheCachedSkillsAndEvictsThePlayer() {
            // Arrange
            skillCache.saveSkill(player, new Skill(10, 500, SkillType.MINING));

            // Act
            saveOnDatabaseThread();
            service.unloadPlayer(player);

            // Assert
            assertThat(skillCache.getSkill(player, SkillType.MINING)).isEmpty();
            assertThat(skillsDao.getSkill(player, SkillType.MINING)).map(Skill::snapshot)
                    .contains(new SkillSnapshot(10, 500, SkillType.MINING));
        }

        @Test
        void doesNothingForAPlayerThatIsNotCached() {
            // Act
            saveOnDatabaseThread();
            service.unloadPlayer(player);

            // Assert
            assertThat(skillCache.getAllCached()).extracting(PlayerSkills::player).doesNotContain(player);
            assertThat(skillsDao.getSkills(player).skills()).isEmpty();
        }
    }

    @Nested
    class SaveIsAtomic {

        @Test
        void storesNoSkillWhenTheBatchFailsAfterAnEarlierSkillWasWritten() {
            // Arrange
            // The second skill of a player is rejected, so the batch fails after its first row was written.
            database.dsl().execute("CREATE TRIGGER reject_second_skill BEFORE INSERT ON skills "
                    + "WHEN EXISTS (SELECT 1 FROM skills WHERE player_id = NEW.player_id) "
                    + "BEGIN SELECT RAISE(ABORT, 'second skill rejected'); END");
            skillCache.saveSkill(player, new Skill(10, 500, SkillType.MINING));
            skillCache.saveSkill(player, new Skill(5, 200, SkillType.COMBAT));

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread());

            // Assert
            assertThat(thrown)
                    .as("the failure of the batch is reported")
                    .isInstanceOf(DataAccessException.class);
            assertThat(skillsDao.getSkills(player).skills())
                    .as("the skill written before the failing one is rolled back")
                    .isEmpty();
        }
    }

    @Nested
    class SaveAll {

        @Test
        void storesEveryCachedPlayer() {
            // Arrange
            UUID otherPlayer = UUID.randomUUID();
            skillCache.saveSkill(player, new Skill(10, 500, SkillType.MINING));
            skillCache.saveSkill(otherPlayer, new Skill(20, 1000, SkillType.COMBAT));

            // Act
            service.saveAll();

            // Assert
            assertThat(skillsDao.getSkill(player, SkillType.MINING)).map(Skill::getAbilityLevel).contains(10);
            assertThat(skillsDao.getSkill(otherPlayer, SkillType.COMBAT)).map(Skill::getAbilityLevel).contains(20);
        }
    }

    /** Saves on the database thread, as the production callers do. */
    private void saveOnDatabaseThread() {
        worker.call(() -> {
            service.savePlayer(player);
            return null;
        });
    }
}
