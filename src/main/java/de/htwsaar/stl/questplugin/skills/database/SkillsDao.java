package de.htwsaar.stl.questplugin.skills.database;

import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * This class is running synchronized.
 */
public interface SkillsDao {

    /** Loads Abilities for given Player
     *
     * @param player Player to look for
     * @return all Abilities
     */
    Map<SkillType, Skill> getSkills(UUID player);


    /** Get Skill for given AbilityType and Player.
     *
     * @param player Player to look for
     * @param skillType to look for
     * @return Ability
     */
    Optional<Skill> getSkill(UUID player, SkillType skillType);


    /** Saves Skills to Database.
     *
     * @param player Player to save
     * @param abilities Set of Skills to save
     */
    void saveSkills(UUID player, Set<Skill> abilities);
}
