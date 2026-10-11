package de.htwsaar.stl.adventara.encounters.infrastructure.status.service;

import de.htwsaar.stl.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStatusService;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCache;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Queries cached outcomes and commits conditional changes before notifying observers. */
@Service
@RequiredArgsConstructor
public class EncounterStatusServiceImpl implements EncounterStatusService {
    private final EncounterCache cache;
    private final DomainEventPublisher events;

    @Override
    public Optional<EncounterStatus> getEncounterStatus(UUID player, String encounterId) {
        return cache.get(player, encounterId);
    }

    @Override
    public Map<String, EncounterStatus> getAllFor(UUID player) {
        return cache.getAll(player);
    }

    @Override
    public Set<String> getEncountersWithStatus(UUID player, EncounterStatus status) {
        Objects.requireNonNull(status, "status");
        return cache.getAll(player).entrySet().stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean compareAndSetStatus(UUID player, String encounterId,
                                       EncounterStatus expected, EncounterStatus status) {
        if (!cache.compareAndSet(player, encounterId, expected, status)) {
            return false;
        }
        events.publish(new EncounterStatusUpdatedEvent(player, encounterId, expected, status));
        return true;
    }
}
