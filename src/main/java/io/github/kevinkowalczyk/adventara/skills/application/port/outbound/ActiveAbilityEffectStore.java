package io.github.kevinkowalczyk.adventara.skills.application.port.outbound;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;

import java.time.Duration;
import java.util.UUID;

/**
 * Manages temporary active effects associated with player abilities.
 *
 * <p>An active effect is considered active for the specified duration after
 * activation. This service is responsible only for tracking the effect state
 * and does not define the behavior of the effect itself.</p>
 */
public interface ActiveAbilityEffectStore {

    /**
     * Checks whether an ability's active effect is currently active for a player.
     *
     * @param player the unique ID of the player
     * @param abilityType the type of the ability
     * @return {@code true} if the effect is currently active, otherwise {@code false}
     */
    boolean isActive(UUID player, AbilityType abilityType);

    /**
     * Activates an ability's effect for the specified duration.
     *
     * @param player the unique ID of the player
     * @param abilityType the type of the ability
     * @param duration the duration for which the effect remains active
     */
    void activate(UUID player, AbilityType abilityType, Duration duration);

    /** Returns the longest remaining effect duration, or zero if no effect is active. */
    Duration longestDuration(UUID player);

    /** Removes all stored effects for this player. */
    void remove(UUID player);

}
