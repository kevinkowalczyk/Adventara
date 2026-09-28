package de.htwsaar.stl.adventara.skills.database;

import de.htwsaar.stl.adventara.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.database.AsyncSkillsDao;
import de.htwsaar.stl.adventara.skills.infrastructure.database.AsyncSkillsDaoImpl;
import de.htwsaar.stl.adventara.skills.infrastructure.database.SkillsDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AsyncSkillsDaoImplTest {

    private SkillsDao skillsDao;
    private QueuedExecutor executor;
    private AsyncSkillsDao asyncSkillsDao;

    @BeforeEach
    void setup() {
        skillsDao = mock(SkillsDao.class);
        executor = new QueuedExecutor();
        asyncSkillsDao = new AsyncSkillsDaoImpl(skillsDao, executor);
    }

    @Test
    void saveSkills_ShouldExecuteThroughConfiguredExecutor() {
        UUID player = UUID.randomUUID();
        List<SkillSnapshot> snapshots = List.of(
                new SkillSnapshot(4, 90, SkillType.COMBAT)
        );

        CompletableFuture<Void> result = asyncSkillsDao.saveSkills(player, snapshots);

        assertThat(result).isNotDone();
        verifyNoInteractions(skillsDao);

        executor.runNext();

        assertThat(result).isCompleted();
        verify(skillsDao).saveSkills(player, snapshots);
    }

    @Test
    void saveSkills_ShouldDetachCollectionBeforeAsyncExecution() {
        UUID player = UUID.randomUUID();
        SkillSnapshot snapshot = new SkillSnapshot(6, 210, SkillType.MINING);
        Collection<SkillSnapshot> mutableSnapshots = new ArrayList<>(List.of(snapshot));

        CompletableFuture<Void> result = asyncSkillsDao.saveSkills(player, mutableSnapshots);
        mutableSnapshots.clear();
        executor.runNext();

        assertThat(result).isCompleted();
        verify(skillsDao).saveSkills(player, List.of(snapshot));
    }

    @Test
    void saveSkills_ShouldCompleteExceptionally_WhenDaoFails() {
        UUID player = UUID.randomUUID();
        List<SkillSnapshot> snapshots = List.of(
                new SkillSnapshot(4, 90, SkillType.COMBAT)
        );
        IllegalStateException failure = new IllegalStateException("database unavailable");
        doThrow(failure).when(skillsDao).saveSkills(player, snapshots);

        CompletableFuture<Void> result = asyncSkillsDao.saveSkills(player, snapshots);
        executor.runNext();

        assertThat(result).isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCause(failure);
    }

    @Test
    void getSkills_ShouldReturnDaoResultAfterExecutorRuns() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Skill combatSkill = new Skill(4, 90, SkillType.COMBAT);
        Map<SkillType, Skill> skills = Map.of(SkillType.COMBAT, combatSkill);
        when(skillsDao.getSkills(playerId)).thenReturn(skills);

        // Act
        CompletableFuture<Map<SkillType, Skill>> result = asyncSkillsDao.getSkills(playerId);
        assertThat(result).as("database reads should wait for the configured executor").isNotDone();
        executor.runNext();

        // Assert
        assertThat(result.join()).as("the asynchronous result should preserve DAO data")
                .containsExactlyEntriesOf(skills);
        verify(skillsDao).getSkills(playerId);
    }

    @Test
    void getSkill_ShouldReturnRequestedSkill() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Skill skill = new Skill(5, 120, SkillType.MINING);
        when(skillsDao.getSkill(playerId, SkillType.MINING)).thenReturn(Optional.of(skill));

        // Act
        CompletableFuture<Optional<Skill>> result = asyncSkillsDao.getSkill(playerId, SkillType.MINING);
        executor.runNext();

        // Assert
        assertThat(result.join()).as("the requested skill should be returned from the DAO")
                .contains(skill);
        verify(skillsDao).getSkill(playerId, SkillType.MINING);
    }

    @Test
    void getSkills_ShouldPropagateDaoFailureThroughFuture() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        IllegalStateException failure = new IllegalStateException("database unavailable");
        when(skillsDao.getSkills(playerId)).thenThrow(failure);

        // Act
        CompletableFuture<Map<SkillType, Skill>> result = asyncSkillsDao.getSkills(playerId);
        executor.runNext();

        // Assert
        assertThat(result).as("a failed read should complete the future exceptionally")
                .isCompletedExceptionally();
        assertThatThrownBy(result::join).hasCause(failure);
    }

    private static final class QueuedExecutor implements Executor {

        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public void execute(Runnable command) {
            tasks.add(command);
        }

        void runNext() {
            assertThat(tasks).hasSize(1);
            tasks.remove().run();
        }
    }
}
