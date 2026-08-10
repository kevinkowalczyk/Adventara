package de.htwsaar.stl.questplugin.ability.database;

import de.htwsaar.stl.questplugin.ability.model.Ability;
import de.htwsaar.stl.questplugin.ability.model.AbilityType;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface AbilitiesDao {

    /** Loads Abilities for given Player
     *
     * @param player Player to look for
     * @return all Abilities
     */
    Map<AbilityType, Ability> getAbilities(UUID player);


    /** Get QuestProgress for given Quest and Player.
     *
     * @param player Player to look for
     * @param abilityType to look for
     * @return Ability
     */
    Optional<Ability> getAbility(UUID player, AbilityType abilityType);


    /** Saves the Ability in Database.
     *
     * @param player Player to save
     * @param abilities Set of abilities to save
     */
    void saveAbilities(UUID player, Set<Ability> abilities);
}
