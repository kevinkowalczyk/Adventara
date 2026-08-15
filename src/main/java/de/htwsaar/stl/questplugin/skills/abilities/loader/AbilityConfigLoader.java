package de.htwsaar.stl.questplugin.skills.abilities.loader;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.model.SkillType;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;

@Component
public class AbilityConfigLoader {

    private final Yaml yaml = new Yaml();

    public List<AbilityDefinition> load(InputStream is) {
        Map<String, Object> raw = yaml.load(is);

        Map<String, Object> skills =
                (Map<String, Object>) raw.get("skills");

        List<AbilityDefinition> definitions = new ArrayList<>();

        for (var skillEntry : skills.entrySet()) {
            SkillType skill = SkillType.valueOf(skillEntry.getKey());
            Map<String, Object> abilities = (Map<String, Object>) skillEntry.getValue();

            for (var abilityEntry : abilities.entrySet()) {
                AbilityType abilityType = AbilityType.valueOf(abilityEntry.getKey());
                Map<Integer, Double> levelValues = (Map<Integer, Double>) abilityEntry.getValue();

                NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();
                levelValues.forEach((level, value) -> levels.put(level, new AbilityValue(value)));

                validateBaseline(skill, abilityType, levels);
                definitions.add(new AbilityDefinition(skill, abilityType, levels));
            }

        }

        return definitions;
    }

    private void validateBaseline(SkillType skillType, AbilityType abilityType, NavigableMap<Integer, AbilityValue> levels) {
        if (!levels.containsKey(1)) {
            throw new IllegalStateException(
                    "Missing Baseline-Value (Level 1) for " + skillType + "/" + abilityType
            );
        }
    }
}