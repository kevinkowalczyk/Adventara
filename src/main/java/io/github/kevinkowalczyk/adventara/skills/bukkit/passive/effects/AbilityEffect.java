package io.github.kevinkowalczyk.adventara.skills.bukkit.passive.effects;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import org.bukkit.entity.Player;

/**
 * Applies a permanent passive ability value to a player.
 *
 * <p>Implementations replace the platform attribute's base value so applying the same value more
 * than once remains idempotent.
 */
public interface AbilityEffect {

    /** @return the domain ability identity implemented by this Bukkit effect */
    AbilityType type();

    /**
     * Replaces the requested value while executing in the player's owning scheduler context.
     *
     * @param player player whose attribute is changed
     * @param value configured ability value
     * @return {@code true} when the effect was applied, or {@code false} when the required
     *     platform attribute is unavailable
     */
    boolean apply(Player player, AbilityValue value);

}
