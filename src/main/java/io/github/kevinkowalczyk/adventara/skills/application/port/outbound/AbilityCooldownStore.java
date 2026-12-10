package io.github.kevinkowalczyk.adventara.skills.application.port.outbound;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;

import java.time.Duration;
import java.util.UUID;

/**
 * Manages cooldowns for player abilities.
 *
 * <p>A cooldown is tracked independently for each player and
 * {@link AbilityType}. Implementations are responsible for determining
 * whether an ability can currently be activated and for tracking the
 * remaining cooldown duration.</p>
 */
public interface AbilityCooldownStore {

    /**
     * Checks whether the given ability is currently available for the player.
     *
     * @param player the player whose cooldown should be checked
     * @param abilityType the ability to check
     * @return {@code true} if the ability is not on cooldown
     */
    boolean isAvailable(UUID player, AbilityType abilityType);

    /**
     * Returns the remaining cooldown duration for the given ability.
     *
     * <p>If no cooldown is active, the returned duration is
     * {@link Duration#ZERO}.</p>
     *
     * @param player the player whose cooldown should be checked
     * @param abilityType the ability to check
     * @return the remaining cooldown duration, or {@link Duration#ZERO}
     *         if the ability is available
     */
    Duration getRemaining(UUID player, AbilityType abilityType);

    /** Returns the longest remaining cooldown, or zero if all abilities are available. */
    Duration longestDuration(UUID player);

    /**
     * Starts or resets the cooldown for the given ability.
     *
     * @param player the player for whom the cooldown should be triggered
     * @param abilityType the ability whose cooldown should be triggered
     * @param duration the duration of the cooldown
     */
    void trigger(UUID player, AbilityType abilityType, Duration duration);

    /** Removes all stored cooldowns for this player. */
    void remove(UUID player);

}
