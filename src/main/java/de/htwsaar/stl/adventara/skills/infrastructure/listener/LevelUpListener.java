package de.htwsaar.stl.adventara.skills.infrastructure.listener;

import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestUnlockUseCase;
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

    private final QuestUnlockUseCase questUnlocks;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onLevelUp(LevelUpEvent event) {
        questUnlocks.unlockEligible(event.getPlayer());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
