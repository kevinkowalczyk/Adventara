package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

import java.util.Optional;

/**
 * Provides access to and evaluates passive ability effects based on a
 * player's skill type and level.
 *
 * <p>This service is primarily used for ability-based mechanics that are
 * evaluated during gameplay, such as double-drop chances, XP multipliers,
 * or tree-felling chances. Values are resolved through the registered
 * ability definitions and their applicable skill level.</p>
 */
public interface AbilityService {

    /**
     * Rolls whether a double drop should occur for the specified skill and level.
     *
     * <p>The configured ability value is treated as a probability between
     * {@code 0.0} and {@code 1.0}.</p>
     *
     * @param skillType the skill for which the chance is evaluated
     * @param level the player's current skill level
     * @return {@code true} if the double drop occurs, otherwise {@code false}
     */
    boolean rollDoubleDrop(SkillType skillType, int level);

    /**
     * Returns the XP multiplier applicable to the specified skill and level.
     *
     * @param skillType the skill for which the multiplier is evaluated
     * @param level the player's current skill level
     * @return the applicable XP multiplier, or {@code 1.0} if none is configured
     */
    double getXpMultiplier(SkillType skillType, int level);

    /**
     * Rolls whether the tree-felling ability should trigger for the specified
     * skill and level.
     *
     * <p>The configured ability value is treated as a probability between
     * {@code 0.0} and {@code 1.0}.</p>
     *
     * @param skillType the skill for which the chance is evaluated
     * @param level the player's current skill level
     * @return {@code true} if the tree-felling effect triggers, otherwise {@code false}
     */
    boolean fellWholeTree(SkillType skillType, int level);

    /**
     * Returns the ability value applicable to the specified skill, ability,
     * and level.
     *
     * @param skillType the skill associated with the ability
     * @param abilityType the ability whose value is requested
     * @param level the player's current skill level
     * @return the applicable ability value, or an empty {@link Optional} if none exists
     */
    Optional<AbilityValue> getAbilityValue(SkillType skillType, AbilityType abilityType, int level);
}