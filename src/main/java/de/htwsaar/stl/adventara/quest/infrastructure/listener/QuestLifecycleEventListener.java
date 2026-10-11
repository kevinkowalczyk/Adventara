package de.htwsaar.stl.adventara.quest.infrastructure.listener;

import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import de.htwsaar.stl.adventara.quest.domain.events.status.NpcInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Translates quest domain events into lifecycle use-case calls on the publishing thread. */
@Component
@RequiredArgsConstructor
public class QuestLifecycleEventListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final QuestInteractionUseCase interactions;
    private final QuestReadinessUseCase readiness;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onQuestReady(QuestReadyEvent event) {
        readiness.markReady(event.getPlayer(), event.getQuestKey());
    }

    @Subscribe
    public void onQuestInteraction(QuestInteractionEvent event) {
        interactions.interact(event.getPlayer(), event.getQuestKey());
    }

    @Subscribe
    public void onNpcInteraction(NpcInteractionEvent event) {
        interactions.interactAtNpc(event.getPlayer(), event.getQuestKey(), event.getNpcId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
