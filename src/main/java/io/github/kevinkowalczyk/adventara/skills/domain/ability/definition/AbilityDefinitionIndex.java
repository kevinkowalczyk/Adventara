package io.github.kevinkowalczyk.adventara.skills.domain.ability.definition;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/** Immutable lookup shared by ability gameplay rules and passive-effect selection. */
public final class AbilityDefinitionIndex {

    private final Map<SkillType, Map<AbilityType, NavigableMap<Integer, AbilityValue>>> abilities;

    /**
     * Snapshots definitions in configured order; the last duplicate skill/ability definition wins.
     *
     * @param definitions non-null definitions with non-null skills, abilities and threshold maps
     */
    public AbilityDefinitionIndex(List<AbilityDefinition> definitions) {
        Objects.requireNonNull(definitions, "definitions");
        Map<SkillType, Map<AbilityType, NavigableMap<Integer, AbilityValue>>> indexed =
                new EnumMap<>(SkillType.class);
        for (AbilityDefinition definition : definitions) {
            Objects.requireNonNull(definition, "definition");
            Objects.requireNonNull(definition.skill(), "skill");
            Objects.requireNonNull(definition.ability(), "ability");
            NavigableMap<Integer, AbilityValue> thresholds = new TreeMap<>(definition.levels());
            thresholds.values().forEach(value -> Objects.requireNonNull(value, "ability value"));
            indexed.computeIfAbsent(definition.skill(), ignored -> new EnumMap<>(AbilityType.class))
                    .put(definition.ability(), Collections.unmodifiableNavigableMap(thresholds));
        }
        indexed.replaceAll((skill, definitionsForSkill) -> Collections.unmodifiableMap(definitionsForSkill));
        abilities = Collections.unmodifiableMap(indexed);
    }

    /**
     * Returns the immutable configured thresholds for one skill and ability.
     *
     * @param skill skill whose definitions are inspected
     * @param ability ability whose thresholds are inspected
     * @return ordered thresholds, or an immutable empty map when no definition exists
     */
    public NavigableMap<Integer, AbilityValue> levelsFor(SkillType skill, AbilityType ability) {
        return abilities.getOrDefault(skill, Map.of())
                .getOrDefault(ability, Collections.emptyNavigableMap());
    }

    /**
     * Returns the configured ability identities for a skill.
     *
     * @param skill skill whose definitions are inspected
     * @return immutable identities, or an empty set when the skill is absent
     */
    public Set<AbilityType> abilityTypesFor(SkillType skill) {
        return abilities.getOrDefault(skill, Map.of()).keySet();
    }

    /**
     * Finds the value at the greatest threshold no higher than the player's level.
     *
     * @param skill skill whose definition is inspected
     * @param ability ability whose value is selected
     * @param playerLevel current level; levels below the first threshold produce no value
     * @return matching value, or empty when no threshold or definition applies
     */
    public Optional<AbilityValue> highestApplicableAbility(
            SkillType skill, AbilityType ability, int playerLevel) {
        return Optional.ofNullable(levelsFor(skill, ability).floorEntry(playerLevel))
                .map(Map.Entry::getValue);
    }

    /** @return the XP multiplier at the level; never below 1 so it cannot reduce experience */
    public double xpMultiplier(SkillType skill, int playerLevel) {
        return Math.max(1.0, highestApplicableAbility(skill, AbilityType.XP_MULTIPLIER, playerLevel)
                .map(AbilityValue::value)
                .orElse(1.0));
    }
}
