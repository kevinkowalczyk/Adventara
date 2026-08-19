package de.htwsaar.stl.questplugin.skills.abilities.active.activation;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;

import java.util.UUID;

public interface AbilityActivationService {

    ActivationResult activate(UUID player, AbilityType abilityType);

}