package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Translates newly discovered structures into progress for matching objectives. */
@Component
@RequiredArgsConstructor
public class ExplorationQuestProgressListener {

    private final QuestProgressService progressService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void destroy() {
        eventBus.unregister(this);
    }
    
    /** Forwards the already platform-independent discovery type directly. */
    @Subscribe
    private void onStructureDiscovery(StructureDiscoveredEvent event) {
        progressService.handleStructureDiscovery(event.getPlayer(), event.getType());
    }
}
