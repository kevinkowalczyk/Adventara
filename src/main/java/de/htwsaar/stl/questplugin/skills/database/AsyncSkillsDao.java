package de.htwsaar.stl.questplugin.skills.database;

import de.htwsaar.stl.questplugin.skills.model.Skill;
import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * This class is running asynchronized.
 */
public interface AsyncSkillsDao {

    /** Loads Abilities for given Player
     *
     * @param player Player to look for
     * @return all Abilities
     */
    CompletableFuture<Map<SkillType, Skill>> getSkills(UUID player);


    /** Get Skill for given AbilityType and Player.
     *
     * @param player Player to look for
     * @param skillType to look for
     * @return Ability
     */
    CompletableFuture<Optional<Skill>> getSkill(UUID player, SkillType skillType);


    /** Saves Skills to Database.
     *
     * @param player Player to save
     * @param abilities Set of Skills to save
     */
    CompletableFuture<Void> saveSkills(UUID player, Set<Skill> abilities);

}