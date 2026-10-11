package de.htwsaar.stl.adventara.quest.infrastructure.listener;

import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.events.LevelUpEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Unlocks quests whose level requirements are met after a skill level-up. */
@Component
@RequiredArgsConstructor
public class SkillLevelQuestUnlockListener {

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
