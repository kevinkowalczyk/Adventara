package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityUpgrade;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

import java.util.Optional;

/**
 * Provides access to and evaluates passive ability effects based on a
 * player's skill type and level.
 *
 * <p>This service resolves ability values from registered ability definitions
 * and evaluates their effects during gameplay. It provides access to raw
 * ability values, chance-based effects, and derived values such as XP
 * multipliers.</p>
 */
public interface AbilityService {

    /**
     * Determines whether an ability upgrade occurred between two skill levels.
     *
     * @param skillType the skill associated with the ability
     * @param abilityType the ability whose progression is evaluated
     * @param oldLevel the player's previous skill level
     * @param newLevel the player's new skill level
     * @return an {@link AbilityUpgrade} if the ability's value improved,
     *         otherwise an empty {@link Optional}
     */
    Optional<AbilityUpgrade> getUpgrade(
            SkillType skillType,
            AbilityType abilityType,
            int oldLevel,
            int newLevel
    );

    /**
     * Rolls the configured chance for an ability at the specified skill level.
     *
     * <p>If no value is configured for the ability, the roll fails.</p>
     *
     * @param skillType the skill associated with the ability
     * @param abilityType the chance-based ability to evaluate
     * @param level the player's current skill level
     * @return {@code true} if the chance roll succeeds, otherwise {@code false}
     */
    boolean rollChance(
            SkillType skillType,
            AbilityType abilityType,
            int level
    );

    /**
     * Returns the XP multiplier applicable to the specified skill and level.
     *
     * <p>If no XP multiplier is configured, {@code 1.0} is returned.</p>
     *
     * @param skillType the skill for which the multiplier is evaluated
     * @param level the player's current skill level
     * @return the applicable XP multiplier, or {@code 1.0} if none is configured
     */
    double getXpMultiplier(SkillType skillType, int level);

    double getCriticalDamage(SkillType skillType, int level);

    boolean rollLifesteal(SkillType skillType, int level);

    /**
     * Returns whether a Critical Strike occurs for the specified skill and level.
     *
     * @param skillType the skill associated with the ability
     * @param level the player's current skill level
     * @return {@code true} if crit applies, otherwise {@code false}
     */
     boolean rollCriticalDamage(SkillType skillType, int level);

    /**
     * Returns the ability value applicable to the specified skill, ability,
     * and level.
     *
     * <p>The returned value is the highest ability value whose required level
     * does not exceed the player's current skill level.</p>
     *
     * @param skillType the skill associated with the ability
     * @param abilityType the ability whose value is requested
     * @param level the player's current skill level
     * @return the applicable {@link AbilityValue}, or an empty {@link Optional}
     *         if no value is configured for the specified ability and level
     */
    Optional<AbilityValue> getAbilityValue(
            SkillType skillType,
            AbilityType abilityType,
            int level
    );
}