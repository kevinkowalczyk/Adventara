package de.htwsaar.stl.adventara.skills.domain.events;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class AbilityActivatedEvent {

    private final UUID playerId;
    private final AbilityType abilityType;
    private final Duration duration;

}
