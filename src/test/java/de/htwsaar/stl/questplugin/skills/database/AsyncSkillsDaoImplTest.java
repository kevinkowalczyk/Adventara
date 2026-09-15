package de.htwsaar.stl.questplugin.skills.database;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillSnapshot;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.AsyncSkillsDao;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.AsyncSkillsDaoImpl;
import de.htwsaar.stl.questplugin.skills.infrastructure.database.SkillsDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
