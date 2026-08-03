package de.htwsaar.stl.questplugin.progress.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.ExecutorService;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheLoader {

    private final QuestProgressService questProgressService;
    private final EventBus eventBus;
    private final ExecutorService dbExecutor;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerJoinedEvent(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        dbExecutor.execute(() -> questProgressService.loadPlayer(player));
    }
}