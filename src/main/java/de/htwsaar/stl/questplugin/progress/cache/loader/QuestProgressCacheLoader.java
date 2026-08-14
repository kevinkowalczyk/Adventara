package de.htwsaar.stl.questplugin.progress.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheLoader {

    private final QuestProgressPersistenceService persistenceService;
    @Qualifier("progressExecutor")
    private final Executor dbExecutor;
    private final EventBus eventBus;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onPlayerJoin(PlayerJoinedEvent event) {
        dbExecutor.execute(() ->
                persistenceService.loadPlayer(event.getPlayer())
        );
    }
}