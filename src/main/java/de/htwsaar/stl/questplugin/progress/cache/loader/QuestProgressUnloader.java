package de.htwsaar.stl.questplugin.progress.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class QuestProgressUnloader {

    private final QuestProgressPersistenceService persistenceService;
    private final EventBus eventBus;
    @Qualifier("progressExecutor")
    private final Executor dbExecutor;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerLeave(PlayerLeftEvent event) {
        UUID player = event.getPlayer();

        dbExecutor.execute(() -> {
            persistenceService.savePlayer(player);
            persistenceService.unloadPlayer(player);
        });
    }
}