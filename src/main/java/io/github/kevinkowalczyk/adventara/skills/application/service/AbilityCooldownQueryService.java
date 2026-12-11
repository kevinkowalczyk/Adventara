package io.github.kevinkowalczyk.adventara.skills.application.service;

import io.github.kevinkowalczyk.adventara.skills.application.port.outbound.AbilityCooldownStore;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCooldownQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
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
