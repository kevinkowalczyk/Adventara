package de.htwsaar.stl.adventara.quest.infrastructure.progress.database;

import de.htwsaar.stl.adventara.quest.application.port.QuestProgressRepository;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Repository;

/** Runs progress deletions on the progress database executor instead of the gameplay thread. */
@Repository
public class AsyncQuestProgressRepository implements QuestProgressRepository {

    private final QuestProgressDao progressDao;
    private final Executor dbExecutor;

    public AsyncQuestProgressRepository(
            QuestProgressDao progressDao,
            @Qualifier("progressExecutor") Executor dbExecutor
    ) {
        this.progressDao = progressDao;
        this.dbExecutor = dbExecutor;
    }

    @Override
    public CompletionStage<Void> delete(UUID player, String questKey) {
        return CompletableFuture.runAsync(() -> progressDao.removeProgress(player, questKey), dbExecutor);
    }
}
