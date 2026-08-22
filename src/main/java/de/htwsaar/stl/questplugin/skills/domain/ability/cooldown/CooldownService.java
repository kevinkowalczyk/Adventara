package de.htwsaar.stl.questplugin.skills.domain.ability.cooldown;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;

import java.time.Duration;
import java.util.UUID;

public interface CooldownService {

    boolean isAvailable(UUID player, AbilityType abilityType);

    Duration getRemaining(UUID player, AbilityType abilityType);

    void trigger(UUID player, AbilityType abilityType, Duration duration);

}