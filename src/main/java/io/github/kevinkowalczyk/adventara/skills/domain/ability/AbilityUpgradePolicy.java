package io.github.kevinkowalczyk.adventara.skills.domain.ability;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityUpgrade;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Decides which configured abilities improve between two levels of a skill. */
public final class AbilityUpgradePolicy {
    private final AbilityDefinitionIndex definitions;

    public AbilityUpgradePolicy(AbilityDefinitionIndex definitions) {
        this.definitions = Objects.requireNonNull(definitions, "definitions");
    }

    /**
     * Collects the abilities of a skill whose applicable value improved, in configuration order
     * of the skill's abilities.
     *
     * @param skill skill that gained levels
     * @param oldLevel level before the gain
     * @param newLevel level after the gain
     * @return improved abilities; empty when no applicable value exists at either level or the
     *         value did not improve in the ability's direction
     */
    public List<AbilityUpgrade> upgrades(SkillType skill, int oldLevel, int newLevel) {
        List<AbilityUpgrade> upgrades = new ArrayList<>();
        for (AbilityType ability : definitions.abilityTypesFor(skill)) {
            upgrade(skill, ability, oldLevel, newLevel).ifPresent(upgrades::add);
        }
        return List.copyOf(upgrades);
    }

    private Optional<AbilityUpgrade> upgrade(
            SkillType skill, AbilityType ability, int oldLevel, int newLevel) {
        Optional<AbilityValue> before = definitions.highestApplicableAbility(skill, ability, oldLevel);
        Optional<AbilityValue> after = definitions.highestApplicableAbility(skill, ability, newLevel);
        if (before.isEmpty() || after.isEmpty()) {
            return Optional.empty();
        }
        boolean improved = switch (ability.getDirection()) {
            case HIGHER_IS_BETTER -> after.get().value() > before.get().value();
            case LOWER_IS_BETTER -> after.get().value() < before.get().value();
        };
        return improved
                ? Optional.of(new AbilityUpgrade(ability, before.get(), after.get()))
                : Optional.empty();
    }
}
