package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestProgressListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final QuestProgressService progressService;

    /** Uses the immutable death snapshot to check identity and area in one update. */

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onEntityKillEvent(EntityKillEvent event) {
        progressService.handleEntityKill(event.getPlayer(), event.getSource(), event.getPosition());
    }

    /** Sends a single block update covering exact identity and tag objectives together. */
    @Subscribe
    public void onBlockBrokeEvent(BlockBrokenEvent event) {
        progressService.handleBlockBreak(event.getPlayer(), event.getSource());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
