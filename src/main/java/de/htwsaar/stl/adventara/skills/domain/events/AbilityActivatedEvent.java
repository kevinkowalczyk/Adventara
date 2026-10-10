package de.htwsaar.stl.adventara.skills.domain.events;

import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AbilityActivatedEvent implements DomainEvent {

    private final UUID playerId;
    private final AbilityType abilityType;
    private final Duration duration;

}
