package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.quest.domain.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestProgressListener {

    private final EventBus eventBus;
    private final QuestProgressService progressService;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    /** Uses the immutable death snapshot to check identity and area in one update. */
    @Subscribe
    private void onEntityKillEvent(EntityKillEvent event) {
        progressService.handleEntityKill(event.getPlayer(), event.getSource(), event.getPosition());
    }

    /** Sends a single block update covering exact identity and tag objectives together. */
    @Subscribe
    private void onBlockBrokeEvent(BlockBrokenEvent event) {
        progressService.handleBlockBreak(event.getPlayer(), event.getSource());
    }
}
