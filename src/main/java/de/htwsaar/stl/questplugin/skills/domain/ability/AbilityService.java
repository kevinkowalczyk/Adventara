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
 * <p>This service is primarily used for ability-based mechanics that are
 * evaluated during gameplay, such as double-drop chances, XP multipliers,
 * or tree-felling chances. Values are resolved through the registered
 * ability definitions and their applicable skill level.</p>
 */
public interface AbilityService {

    Optional<AbilityUpgrade> getUpgrade(SkillType skillType, AbilityType abilityType, int oldLevel, int newLevel);

    boolean rollChance(SkillType skillType, AbilityType abilityType, int level);

    /**
     * Returns the XP multiplier applicable to the specified skill and level.
     *
     * @param skillType the skill for which the multiplier is evaluated
     * @param level the player's current skill level
     * @return the applicable XP multiplier, or {@code 1.0} if none is configured
     */
    double getXpMultiplier(SkillType skillType, int level);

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