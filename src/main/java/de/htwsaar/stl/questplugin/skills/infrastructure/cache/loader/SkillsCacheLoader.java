package de.htwsaar.stl.questplugin.skills.infrastructure.cache.loader;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.Executor;

@Component
@RequiredArgsConstructor
public class SkillsCacheLoader {

    private final SkillPersistenceService skillPersistenceService;
    @Qualifier("skillExecutor")
    private final Executor dbExecutor;
    private final EventBus eventBus;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onPlayerJoin(PlayerJoinedEvent event) {
        dbExecutor.execute(() ->
                skillPersistenceService.loadPlayer(event.getPlayer())
        );
    }
}
