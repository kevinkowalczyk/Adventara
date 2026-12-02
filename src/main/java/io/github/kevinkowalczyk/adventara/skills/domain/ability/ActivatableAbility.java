package io.github.kevinkowalczyk.adventara.skills.domain.ability;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * A skill ability a player can trigger on demand. The configured value at the player's level is
 * the cooldown in seconds; a value above zero means the ability is unlocked.
 *
 * @param skill skill whose level selects the configured value
 * @param ability ability identity
 * @param activeDuration how long the effect stays active once triggered
 */
public record ActivatableAbility(SkillType skill, AbilityType ability, Duration activeDuration) {

    private static final Duration ACTIVE_DURATION = Duration.ofSeconds(15);

    /** All abilities that can be triggered on demand. */
    public static final List<ActivatableAbility> ALL = List.of(
            new ActivatableAbility(SkillType.WOODCUTTING, AbilityType.TREE_FELLER, ACTIVE_DURATION),
            new ActivatableAbility(SkillType.MINING, AbilityType.SUPER_BREAKER, ACTIVE_DURATION)
    );

    public ActivatableAbility {
        Objects.requireNonNull(skill, "skill");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(activeDuration, "activeDuration");
    }

    /**
     * @param definitions configured ability values
     * @param level the player's skill level
     * @return whether the configured value at the level is above zero
     */
    public boolean isUnlocked(AbilityDefinitionIndex definitions, int level) {
        return definitions.highestApplicableAbility(skill, ability, level)
                .map(AbilityValue::value)
                .map(value -> value > 0.0)
                .orElse(false);
    }

    /**
     * @param definitions configured ability values
     * @param level the player's skill level
     * @return the cooldown applied after activation
     * @throws IllegalArgumentException if no positive cooldown is configured at the level
     */
    public Duration cooldownAt(AbilityDefinitionIndex definitions, int level) {
        return definitions.highestApplicableAbility(skill, ability, level)
                .map(AbilityValue::value)
                .filter(value -> value > 0.0)
                .map(seconds -> Duration.ofNanos(Math.round(seconds * 1_000_000_000D)))
                .orElseThrow(() -> new IllegalArgumentException(
                        ability + " has no valid Cooldown at level: " + level)
                );
    }
}
