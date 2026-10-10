package de.htwsaar.stl.adventara.skills.infrastructure.listener;

import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LevelUpListener {

    private final DomainEventSubscriptions eventSubscriptions;

    private final QuestLifecycleService questLifecycleService;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onLevelUp(LevelUpEvent event) {
        questLifecycleService.unlockQuests(event.getPlayer());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
