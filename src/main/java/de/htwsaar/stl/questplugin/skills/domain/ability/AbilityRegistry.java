package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.definition.AbilityDefinition;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class AbilityRegistry {

    private final Map<SkillType, Map<AbilityType, NavigableMap<Integer, AbilityValue>>> abilitiesBySkill;

    public AbilityRegistry(List<AbilityDefinition> definitions) {
        this.abilitiesBySkill = new EnumMap<>(SkillType.class);

        for (AbilityDefinition def : definitions) {
            abilitiesBySkill
                    .computeIfAbsent(def.skill(), k -> new EnumMap<>(AbilityType.class))
                    .put(def.ability(), def.levels());
        }
    }

    public NavigableMap<Integer, AbilityValue> levelsFor(SkillType skillType, AbilityType abilityType) {
        return abilitiesBySkill
                .getOrDefault(skillType, Map.of())
                .getOrDefault(abilityType, new TreeMap<>());
    }


    public Set<AbilityType> abilityTypesFor(SkillType skillType) {
        return abilitiesBySkill.getOrDefault(skillType, Map.of()).keySet();
    }

    public Optional<AbilityValue> highestApplicableAbility(SkillType skillType, AbilityType abilityType, int playerLevel) {
        NavigableMap<Integer, AbilityValue> levelMap = abilitiesBySkill
                .getOrDefault(skillType, Map.of())
                .get(abilityType);

        if (levelMap == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                levelMap.floorEntry(playerLevel))
                .map(Map.Entry::getValue);
    }
}