package de.htwsaar.stl.questplugin.skills.infrastructure.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class SkillsCacheUnloader {

    private final SkillPersistenceService skillPersistenceService;
    private final EventBus eventBus;
    @Qualifier("skillExecutor")
    private final Executor dbExecutor;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    private void onPlayerLeave(PlayerLeftEvent event) {
        UUID player = event.getPlayer();

        dbExecutor.execute(() -> {
            skillPersistenceService.savePlayer(player);
            skillPersistenceService.unloadPlayer(player);
        });
    }
}
