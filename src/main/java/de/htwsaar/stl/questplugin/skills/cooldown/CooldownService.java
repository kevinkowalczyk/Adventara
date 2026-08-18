package de.htwsaar.stl.questplugin.skills.cooldown;

import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.time.Duration;
import java.util.UUID;

public interface CooldownService {

    boolean isAvailable(UUID player, SkillType skillType);

    Duration getRemaining(UUID player, SkillType skillType);

    void trigger(UUID player, SkillType skillType, Duration duration);

}