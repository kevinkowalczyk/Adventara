package de.htwsaar.stl.questplugin.ability.service;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.model.XpSource;

import java.util.UUID;

public interface AbilityService {

    void addExperience(UUID player, int amount, AbilityType abilityType, XpSource source);

    int getLevel(UUID player, AbilityType abilityType);

}
