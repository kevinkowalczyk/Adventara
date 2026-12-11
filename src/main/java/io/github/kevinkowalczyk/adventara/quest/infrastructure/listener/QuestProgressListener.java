package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestProgressListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final QuestProgressRecorder progressRecorder;

    /** Uses the immutable death snapshot to check identity and area in one update. */

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onEntityKillEvent(EntityKillEvent event) {
        progressRecorder.onEntityKill(event.getPlayer(), event.getSource(), event.getPosition());
    }

    /** Sends a single block update covering exact identity and tag objectives together. */
    @Subscribe
    public void onBlockBrokeEvent(BlockBrokenEvent event) {
        progressRecorder.onBlockBreak(event.getPlayer(), event.getSource());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
