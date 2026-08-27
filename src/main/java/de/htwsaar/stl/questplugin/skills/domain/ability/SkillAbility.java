package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

import java.time.Duration;
import java.util.UUID;

/**
 * Represents an activatable ability belonging to a specific skill.
 *
 * <p>An ability defines its identity, cooldown, active duration, unlock
 * requirements, and activation behavior. Implementations are responsible
 * for executing the actual effect of the ability when activated.</p>
 */
public interface SkillAbility {

    /**
     * Returns the skill this ability belongs to.
     *
     * @return the associated skill type
     */
    SkillType skillType();

    /**
     * Returns the unique type of this ability.
     *
     * @return the ability type
     */
    AbilityType abilityType();

    /**
     * Returns the cooldown applied after the ability is activated.
     *
     * @param skillLevel the player's current skill level
     * @return the cooldown duration
     * */
    Duration getCooldown(int skillLevel);

    /**
     * Returns the duration for which the ability's effect remains active.
     *
     * @return the active effect duration
     */
    Duration getActiveDuration();

    /**
     * Checks whether the ability is unlocked at the specified skill level.
     *
     * @param level the player's current skill level
     * @return {@code true} if the ability is unlocked, otherwise {@code false}
     */
    boolean isUnlocked(int level);

    /**
     * Activates the ability for the specified player.
     *
     * <p>The implementation is responsible for executing the actual behavior
     * of the ability. Cooldown handling is managed separately by the
     * ability activation service.</p>
     *
     * @param player the unique ID of the player activating the ability
     */
    void activate(UUID player);
}