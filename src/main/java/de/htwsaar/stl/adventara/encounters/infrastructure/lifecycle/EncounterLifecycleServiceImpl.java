package de.htwsaar.stl.adventara.encounters.infrastructure.lifecycle;

import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterLifecycleService;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Maps explicit result actions to the guarded status lifecycle. */
@Service
@RequiredArgsConstructor
public class EncounterLifecycleServiceImpl implements EncounterLifecycleService {
    private final EncounterStatusService statuses;

    @Override
    public boolean completeEncounter(UUID player, String encounterId) {
        return transitionTo(player, encounterId, EncounterStatus.COMPLETED);
    }

    @Override
    public boolean failEncounter(UUID player, String encounterId) {
        return transitionTo(player, encounterId, EncounterStatus.FAILED);
    }

    /** Checks the current outcome once and commits an allowed transition without retrying. */
    private boolean transitionTo(UUID player, String encounterId, EncounterStatus status) {
        return statuses.getEncounterStatus(player, encounterId)
                .filter(previous -> previous.canTransitionTo(status))
                .map(previous -> statuses.compareAndSetStatus(
                        player, encounterId, previous, status)
                )
                .orElse(false);
    }
}
