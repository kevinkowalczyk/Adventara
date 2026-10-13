package de.htwsaar.stl.adventara.skills.application.service;

import de.htwsaar.stl.adventara.skills.application.port.AbilityCooldownStore;
import de.htwsaar.stl.adventara.skills.application.port.inbound.AbilityCooldownQuery;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AbilityCooldownQueryService implements AbilityCooldownQuery {
    private final AbilityCooldownStore cooldowns;

    @Override
    public Duration remaining(UUID player, AbilityType ability) {
        Duration remaining = cooldowns.getRemaining(player, ability);
        return remaining.isNegative() ? Duration.ZERO : remaining;
    }
}
