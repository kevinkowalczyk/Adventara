package de.htwsaar.stl.questplugin.progress.cache.loader;

import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheLoader {

    private final QuestProgressService questProgressService;
    @Qualifier("progressExecutor")
    private final Executor dbExecutor;

    public CompletableFuture<Void> loadPlayer(UUID player) {
        return CompletableFuture.runAsync(() ->
                questProgressService.loadPlayer(player), dbExecutor);
    }
}