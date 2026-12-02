package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.UUID;

/** Remaining cooldown without triggering or resetting the ability. */
public interface AbilityCooldownQuery {
    Duration remaining(UUID player, AbilityType ability);
}
