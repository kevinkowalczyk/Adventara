package de.htwsaar.stl.questplugin.status.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.MainThreadExecutor;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.Executor;

/**
 * Loads a player's quest status from the database into the in-memory cache
 * and adds entries for any quests the player does not have yet
 * (e.g. quests added after the player's last join).
 *
 * <p>The database operations run asynchronously on {@code statusExecutor}.
 * Once the player's quest state is fully loaded and initialized, the
 * {@link QuestLifecycleService#unlockQuests(UUID)} operation is scheduled
 * on the game's main thread via {@link MainThreadExecutor}.</p>
 *
 * <p>This ensures that all quest statuses are available in the cache before
 * the lifecycle service evaluates which quests can be unlocked and publishes
 * the corresponding events.</p>
 */
@Component
@RequiredArgsConstructor
public class QuestStatusCacheLoader {

    private final QuestStatusService statusService;
    private final QuestStatusPersistenceService persistenceService;
    private final MainThreadExecutor mainThreadExecutor;

    @Qualifier("statusExecutor")
    private final Executor dbExecutor;

    private final EventBus eventBus;
    private final QuestLifecycleService lifecycleService;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onPlayerJoin(PlayerJoinedEvent event) {
        dbExecutor.execute(() -> {
            persistenceService.loadPlayer(event.getPlayer());

            Collection<Quest> missing = statusService.findMissingQuests(event.getPlayer());

            if (!missing.isEmpty()) {
                statusService.addMissingQuests(event.getPlayer(), missing);
            }

            mainThreadExecutor.execute(() ->
                    lifecycleService.unlockQuests(event.getPlayer())
            );
        });
    }
}