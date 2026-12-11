package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterOutcomeRecorder;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Applies encounter outcomes with a single compare-and-set attempt and publishes the status
 * update only after the store accepted the change.
 */
@Service
@RequiredArgsConstructor
public class EncounterOutcomeService implements EncounterOutcomeRecorder {
    private final EncounterStatusStore statuses;
    private final DomainEventPublisher events;

    @Override
    public boolean completeEncounter(UUID player, EncounterId encounterId) {
        return transitionTo(player, encounterId, EncounterStatus.COMPLETED);
    }

    @Override
    public boolean failEncounter(UUID player, EncounterId encounterId) {
        return transitionTo(player, encounterId, EncounterStatus.FAILED);
    }

    private boolean transitionTo(UUID player, EncounterId encounterId, EncounterStatus status) {
        return statuses.get(player, encounterId)
                .filter(previous -> previous.canTransitionTo(status))
                .map(previous -> commit(player, encounterId, previous, status))
                .orElse(false);
    }

    private boolean commit(UUID player, EncounterId encounterId,
                           EncounterStatus expected, EncounterStatus status) {
        if (!statuses.compareAndSet(player, encounterId, expected, status)) {
            return false;
        }
        events.publish(new EncounterStatusUpdatedEvent(player, encounterId, expected, status));
        return true;
    }
}
