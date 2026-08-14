package de.htwsaar.stl.questplugin.skills.cache;

import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.model.Skill;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface SkillCache {

    void saveSkill(UUID player, Skill playerSkill);

    void putAll(UUID player, Map<SkillType, Skill> skills);

    Optional<Skill> getSkill(UUID player, SkillType skillType);

    Map<UUID, Map<SkillType, Skill>> getAllCached();

    Map<SkillType, Skill> remove(UUID player);
}