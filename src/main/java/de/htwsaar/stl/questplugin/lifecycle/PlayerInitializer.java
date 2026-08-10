package de.htwsaar.stl.questplugin.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.ability.cache.loader.AbilitiesCacheLoader;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.events.PlayerLoadedEvent;
import de.htwsaar.stl.questplugin.progress.cache.loader.QuestProgressCacheLoader;
import de.htwsaar.stl.questplugin.status.cache.loader.QuestStatusCacheLoader;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Orchestrates the asynchronous initialization of a player's quest data on join.
 * <p>
 * Loads quest progress and quest status from the database in parallel, each on its
 * own dedicated executor ({@code progressExecutor} / {@code statusExecutor}), then
 * runs {@link QuestLifecycleService#unlockQuests(UUID)} once status load has completed
 */
@Component
@RequiredArgsConstructor
public class PlayerInitializer {

    private final QuestProgressCacheLoader questProgressCacheLoader;
    private final QuestStatusCacheLoader questStatusCacheLoader;
    private final AbilitiesCacheLoader abilitiesCacheLoader;
    private final QuestLifecycleService questLifecycleService;
    @Qualifier("statusExecutor")
    private final Executor dbExecutor;
    private final EventBus eventBus;
    private final Logger logger;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void initializePlayer(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        questProgressCacheLoader.loadPlayer(player);

        abilitiesCacheLoader.loadPlayer(player);

        questStatusCacheLoader.loadPlayer(player)
                .thenRunAsync(() -> {
                            questLifecycleService.unlockQuests(player);
                            eventBus.post(new PlayerLoadedEvent(player));
                        },
                        dbExecutor)
                .exceptionally(ex -> {
                    logger.severe("Error loading player " + player + ": " + ex.getMessage());
                    return null;
                });
    }
}