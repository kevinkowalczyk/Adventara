package de.htwsaar.stl.questplugin.skills.abilities;

import de.htwsaar.stl.questplugin.skills.abilities.loader.AbilityDefinition;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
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