package de.htwsaar.stl.questplugin.status.cache.loader;

import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Loads a player's quest status from the database into the in-memory cache and
 * inserts any quests the player doesn't have an entry for yet (new quests added
 * to the plugin after the player last joined).
 * <p>
 * Runs asynchronously on {@code statusExecutor}. Both steps happen sequentially
 * within the same task to guarantee statuses exist in the cache before
 * {@link QuestLifecycleService#unlockQuests(UUID)} reads them.
 */
@Component
@RequiredArgsConstructor
public class QuestStatusCacheLoader {

    private final QuestStatusService statusService;
    @Qualifier("statusExecutor")
    private final Executor dbExecutor;

    public CompletableFuture<Void> loadPlayer(UUID player) {
        return CompletableFuture.runAsync(() -> {
            statusService.loadPlayer(player);

            Collection<Quest> missing = statusService.findMissingQuests(player);

            if (!missing.isEmpty()) {
                statusService.addMissingQuests(player, missing);
            }
        }, dbExecutor);
    }
}