package io.github.kevinkowalczyk.adventara.skills.domain.ability.definition;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;

import java.util.NavigableMap;

public record AbilityDefinition(
        SkillType skill,
        AbilityType ability,
        NavigableMap<Integer, AbilityValue> levels
) {
}