package de.htwsaar.stl.questplugin.skills.abilities.active;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.time.Duration;
import java.util.UUID;

public interface SkillAbility {

    SkillType skillType();

    AbilityType abilityType();

    Duration getCooldown();

    Duration getActiveDuration();

    boolean isUnlocked(int level);

    void activate(UUID player);
}