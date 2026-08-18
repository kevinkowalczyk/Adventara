package de.htwsaar.stl.questplugin.skills.abilities.active;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;

import java.time.Duration;
import java.util.UUID;

public interface ActiveEffectService {

    boolean isActive(UUID player, AbilityType abilityType);

    void activate(UUID player, AbilityType abilityType, Duration duration);
}