package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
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

    private final QuestProgressRecorder progressRecorder;

    /** Forwards the already platform-independent discovery type directly. */

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onStructureDiscovery(StructureDiscoveredEvent event) {
        progressRecorder.onStructureDiscovery(event.getPlayer(), event.type());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
