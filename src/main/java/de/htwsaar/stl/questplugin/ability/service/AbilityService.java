package de.htwsaar.stl.questplugin.ability.service;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;

import java.util.UUID;

public interface AbilityService {

    void addExperience(UUID player, int amount, AbilityType abilityType );

}
