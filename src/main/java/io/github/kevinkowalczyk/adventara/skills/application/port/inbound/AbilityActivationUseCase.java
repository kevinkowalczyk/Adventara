package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationOutcome;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import java.util.Set;
import java.util.UUID;

/** Lets a player trigger an ability on demand. */
public interface AbilityActivationUseCase {
    /**
     * Checks, in order, that the ability can be triggered, is unlocked at the player's level and
     * is off cooldown; then activates its timed effect, starts the cooldown and publishes an
     * activation event.
     *
     * @param player player triggering the ability
     * @param abilityType ability to trigger
     * @return the outcome, carrying the remaining cooldown when rejected for being on cooldown
     */
    ActivationOutcome activate(UUID player, AbilityType abilityType);

    /** @return abilities that can be triggered on demand */
    Set<AbilityType> activatableAbilities();
}
