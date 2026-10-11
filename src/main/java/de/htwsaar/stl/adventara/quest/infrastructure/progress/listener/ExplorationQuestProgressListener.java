package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Translates newly discovered structures into progress for matching objectives. */
@Component
@RequiredArgsConstructor
public class ExplorationQuestProgressListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final QuestProgressService progressService;

    /** Forwards the already platform-independent discovery type directly. */

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onStructureDiscovery(StructureDiscoveredEvent event) {
        progressService.handleStructureDiscovery(event.getPlayer(), event.getType());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
