package de.htwsaar.stl.adventara.quest.infrastructure.progress.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import org.junit.jupiter.api.Test;

class AsyncQuestProgressRepositoryTest {

    private static final String QUEST_KEY = "gather_timber";

    private final UUID player = UUID.randomUUID();
    private final QuestProgressDao dao = mock(QuestProgressDao.class);
    private final Queue<Runnable> executor = new ArrayDeque<>();
    private final AsyncQuestProgressRepository repository =
            new AsyncQuestProgressRepository(dao, executor::add);

    @Test
    void delete_ShouldRunOnTheDatabaseExecutorInsteadOfTheCaller() {
        CompletionStage<Void> deletion = repository.delete(player, QUEST_KEY);

        verifyNoInteractions(dao);
        assertThat(deletion.toCompletableFuture()).isNotDone();

        executor.remove().run();

        verify(dao).removeProgress(player, QUEST_KEY);
        assertThat(deletion.toCompletableFuture()).isCompleted();
    }

    @Test
    void delete_ShouldCompleteExceptionallyWhenTheDatabaseFails() {
        doThrow(new IllegalStateException("database unavailable"))
                .when(dao).removeProgress(player, QUEST_KEY);

        CompletionStage<Void> deletion = repository.delete(player, QUEST_KEY);
        executor.remove().run();

        assertThat(deletion.toCompletableFuture()).isCompletedExceptionally();
    }
}
