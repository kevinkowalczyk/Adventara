package de.htwsaar.stl.questplugin.skills.abilities.active.cooldown;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.time.Duration;
import java.util.UUID;

public interface CooldownService {

    boolean isAvailable(UUID player, AbilityType abilityType);

    Duration getRemaining(UUID player, AbilityType abilityType);

    void trigger(UUID player, AbilityType abilityType, Duration duration);

}