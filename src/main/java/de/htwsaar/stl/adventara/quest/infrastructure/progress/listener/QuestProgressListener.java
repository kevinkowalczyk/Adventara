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

    @Subscribe
    private void onEntityKillEvent(EntityKillEvent event) {
        event.getTargetType().ifPresent(questTargetType ->
                progressService.handleEntityKill(
                        event.getPlayer(),
                        questTargetType,
                        event.getPosition()
                )
        );
    }

    @Subscribe
    private void onBlockBrokeEvent(BlockBrokenEvent event) {
        event.getTargetType().ifPresent(targetType ->
                progressService.handleProgress(
                        event.getPlayer(),
                        targetType
                )
        );
    }
}