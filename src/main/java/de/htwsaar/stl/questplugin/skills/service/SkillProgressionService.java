package de.htwsaar.stl.questplugin.skills.service;

import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.model.XpSource;

import java.util.List;
import java.util.UUID;

public interface SkillProgressionService {

    void addExperience(UUID player, int amount, SkillType skillType, XpSource source);

    int getLevel(UUID player, SkillType skillType);

    void changeLevel(UUID player, SkillType skillType, int level);

    List<Skill> getSkills(UUID player);

    /**
     * Saves all abilities.
     *
     */
    void saveAll();

    void loadPlayer(UUID player);

    void removePlayerAndSave(UUID player);
}
