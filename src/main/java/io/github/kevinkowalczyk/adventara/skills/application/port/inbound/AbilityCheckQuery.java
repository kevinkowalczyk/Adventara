package io.github.kevinkowalczyk.adventara.skills.application.port.inbound;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Optional;
import java.util.UUID;

/**
 * Answers gameplay questions about a player's abilities. The skill level is read internally;
 * a skill that is not cached counts as level one.
 */
public interface AbilityCheckQuery {
    /**
     * Rolls the configured chance of a percent ability at the player's skill level.
     *
     * @param player player whose skill level selects the chance
     * @param skill skill the ability belongs to
     * @param ability percent ability to roll; other formats never succeed
     * @return whether the roll succeeds; false when no value is configured at the level
     */
    boolean rollChance(UUID player, SkillType skill, AbilityType ability);

    /**
     * @param player player whose skill level selects the value
     * @param skill skill the ability belongs to
     * @param ability ability whose value is requested
     * @return the value at the greatest threshold not above the level, or empty
     */
    Optional<AbilityValue> valueOf(UUID player, SkillType skill, AbilityType ability);

    /**
     * @param player player to check
     * @param ability ability whose timed effect is checked
     * @return whether a timed effect of the ability is currently active
     */
    boolean isActive(UUID player, AbilityType ability);
}
