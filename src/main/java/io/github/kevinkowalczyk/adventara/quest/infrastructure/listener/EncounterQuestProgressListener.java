package io.github.kevinkowalczyk.adventara.quest.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/**
 * Credits completed encounter attempts to active quests of the originating login session.
 * Failures and stale login generations are ignored.
 */
@Component
@RequiredArgsConstructor
public class EncounterQuestProgressListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final QuestProgressRecorder progressRecorder;
    private final PlayerLoadCoordinator playerLoads;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onEncounterFinished(EncounterFinishedEvent event) {
        if (event.outcome() != EncounterOutcome.COMPLETED) {
            return;
        }
        playerLoads.applyIfSameSession(
                new PlayerLoadCoordinator.Session(event.playerId(), event.playerGeneration()),
                () -> progressRecorder.onEncounterCompleted(event.playerId(), event.encounterId()));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
