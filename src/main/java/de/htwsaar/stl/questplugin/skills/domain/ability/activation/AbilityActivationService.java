package de.htwsaar.stl.questplugin.skills.domain.ability.activation;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;

import java.util.UUID;

/**
 * Handles the activation of player abilities.
 *
 * <p>The activation service is responsible for finding the requested ability,
 * validating whether it can be activated, executing it, and applying its
 * cooldown.</p>
 */
public interface AbilityActivationService {

    /**
     * Attempts to activate an ability for the specified player.
     *
     * @param player the unique ID of the player
     * @param abilityType the type of the ability to activate
     * @return the result of the activation attempt
     */
    ActivationResult activate(UUID player, AbilityType abilityType);
}