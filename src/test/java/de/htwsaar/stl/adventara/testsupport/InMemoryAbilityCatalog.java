package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.skills.application.port.inbound.AbilityCatalogQuery;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

/** In-memory ability thresholds for menu and query tests. */
public final class InMemoryAbilityCatalog implements AbilityCatalogQuery {
    private final Map<SkillType, Map<AbilityType, NavigableMap<Integer, AbilityValue>>> values =
            new HashMap<>();

    public void put(SkillType skill, AbilityType ability, Map<Integer, AbilityValue> levels) {
        values.computeIfAbsent(skill, ignored -> new HashMap<>())
                .put(ability, Collections.unmodifiableNavigableMap(new TreeMap<>(levels)));
    }

    @Override
    public Set<AbilityType> abilityTypesFor(SkillType skill) {
        return Set.copyOf(values.getOrDefault(skill, Map.of()).keySet());
    }

    @Override
    public NavigableMap<Integer, AbilityValue> levelsFor(SkillType skill, AbilityType ability) {
        return values.getOrDefault(skill, Map.of()).getOrDefault(
                ability, Collections.emptyNavigableMap());
    }
}
