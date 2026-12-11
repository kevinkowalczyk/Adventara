package io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterOutcomePublisher;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterOutcomeRecorder;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/** Bridges result events to the lifecycle and acknowledges deferred result delivery. */
@Component
@RequiredArgsConstructor
public class EncounterOutcomeListener implements EncounterOutcomePublisher {

    private final DomainEventSubscriptions eventSubscriptions;
    private final DomainEventPublisher eventPublisher;
    private final EncounterOutcomeRecorder outcomes;
    private final PlayerLoadCoordinator playerLoads;
    private final ConcurrentMap<UUID, CompletableFuture<Void>> pending = new ConcurrentHashMap<>();

    @Override
    public CompletionStage<Void> publish(EncounterFinishedEvent event) {
        Objects.requireNonNull(event, "event");
        CompletableFuture<Void> applied = new CompletableFuture<>();
        if (pending.putIfAbsent(event.sessionId(), applied) != null) {
            throw new IllegalStateException(
                    "Encounter result is already pending: " + event.sessionId());
        }
        try {
            eventPublisher.publish(event);
        } catch (RuntimeException failure) {
            pending.remove(event.sessionId(), applied);
            applied.completeExceptionally(failure);
        }
        return applied.minimalCompletionStage();
    }

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void onFinished(EncounterFinishedEvent event) {
        CompletableFuture<Void> applied = pending.get(event.sessionId());
        try {
            playerLoads.applyIfSameSession(new PlayerLoadCoordinator.Session(
                    event.playerId(), event.playerGeneration()), () -> applyOutcome(event));
            if (applied != null) {
                applied.complete(null);
            }
        } catch (RuntimeException failure) {
            if (applied != null) {
                applied.completeExceptionally(failure);
            } else {
                throw failure;
            }
        } finally {
            if (applied != null) {
                pending.remove(event.sessionId(), applied);
            }
        }
    }

    /** Applies an explicit terminal action without touching platform entities or the database. */
    private void applyOutcome(EncounterFinishedEvent event) {
        switch (event.outcome()) {
            case COMPLETED -> outcomes.completeEncounter(event.playerId(), event.encounterId());
            case FAILED -> outcomes.failEncounter(event.playerId(), event.encounterId());
        }
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
