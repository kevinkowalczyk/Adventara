package de.htwsaar.stl.adventara.skills.application.port.inbound;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.UUID;

/** Remaining cooldown without triggering or resetting the ability. */
public interface AbilityCooldownQuery {
    Duration remaining(UUID player, AbilityType ability);
}
