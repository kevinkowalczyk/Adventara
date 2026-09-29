package de.htwsaar.stl.adventara.quest.infrastructure.progress.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.mapper.ExplorationMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Translates newly discovered structures into progress for matching objectives. */
@Component
@RequiredArgsConstructor
public class ExplorationQuestProgressListener {

    private final QuestProgressService progressService;
    private final ExplorationMapper mapper;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void destroy() {
        eventBus.unregister(this);
    }
    
    @Subscribe
    private void onStructureDiscovery(StructureDiscoveredEvent event) {
        mapper.getTargetType(event.getType()).ifPresent(targetType ->
                progressService.handleProgress(event.getPlayer(), targetType)
        );
    }
}
