package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestInteractionUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestReadinessUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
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
        readiness.markReady(event.getPlayer(), event.getQuestId());
    }

    @Subscribe
    public void onQuestInteraction(QuestInteractionEvent event) {
        interactions.interact(event.getPlayer(), event.getQuestId());
    }

    @Subscribe
    public void onNpcInteraction(NpcInteractionEvent event) {
        interactions.interactAtNpc(event.getPlayer(), event.getQuestId(), event.getNpcId());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
