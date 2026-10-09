package de.htwsaar.stl.adventara.skills.infrastructure.ability;

import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityDefinitionIndex;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import java.util.List;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Spring facade over the same immutable definition lookup used by passive-effect selection. */
@Component
public class AbilityRegistry {

    private final AbilityDefinitionIndex definitions;

    public AbilityRegistry(List<AbilityDefinition> definitions) {
        this.definitions = new AbilityDefinitionIndex(definitions);
    }

    public NavigableMap<Integer, AbilityValue> levelsFor(SkillType skill, AbilityType ability) {
        return definitions.levelsFor(skill, ability);
    }

    public Set<AbilityType> abilityTypesFor(SkillType skill) {
        return definitions.abilityTypesFor(skill);
    }

    public Optional<AbilityValue> highestApplicableAbility(
            SkillType skill, AbilityType ability, int level) {
        return definitions.highestApplicableAbility(skill, ability, level);
    }
}
