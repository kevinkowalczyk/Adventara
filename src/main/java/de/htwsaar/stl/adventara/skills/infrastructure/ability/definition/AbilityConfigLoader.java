package de.htwsaar.stl.adventara.skills.infrastructure.ability.definition;

import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityConfigException;
import de.htwsaar.stl.adventara.skills.domain.ability.definition.AbilityDefinition;

import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.*;

/**
 * Parses the Config for Ability Levels. Line Counting is broken when Comments are taking up a separate Line.
 * TODO: use SnakeYAML Nodes instead. Those Nodes contain Methods for getting the specific Line.
 */
@Component
public class AbilityConfigLoader {

    private final Yaml yaml = new Yaml();
    private int line = 1;

    public List<AbilityDefinition> load(InputStream is) {
        Objects.requireNonNull(is, "InputStream can't be null");

        Object rawRoot = yaml.load(is);
        if (rawRoot == null) {
            throw new AbilityConfigException("Config-File is empty or couldn't be parsed");
        }

        this.line = 1;

        Map<String, Object> raw = asMap(rawRoot, "root");
        Map<String, Object> skills = asMap(getRequired(raw, "skills", "root"), "skills");

        List<AbilityDefinition> definitions = new ArrayList<>();

        for (var skillEntry : skills.entrySet()) {
            line++;
            SkillType skillType = parseEnum(SkillType.class, skillEntry.getKey(), "skills");
            Map<String, Object> abilities = asMap(skillEntry.getValue(), "skills." + skillEntry.getKey());

            for (var abilityEntry : abilities.entrySet()) {
                line++;

                AbilityType abilityType = parseEnum(AbilityType.class, abilityEntry.getKey(),
                        "skills." + skillEntry.getKey());

                String path = "skills." + skillEntry.getKey() + "." + abilityEntry.getKey();
                Map<?, ?> rawLevels = asMap(abilityEntry.getValue(), path);
                NavigableMap<Integer, AbilityValue> levels = parseLevels(rawLevels, path);

                validateBaseline(skillType, abilityType, levels);
                definitions.add(new AbilityDefinition(skillType, abilityType, levels));
            }
        }

        return definitions;
    }

    private NavigableMap<Integer, AbilityValue> parseLevels(Map<?, ?> rawLevels, String path) {
        if (rawLevels.isEmpty()) {
            throw new AbilityConfigException("No Level-Values defined under: " + path + " at line: " + line);
        }

        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();

        for (var entry : rawLevels.entrySet()) {
            line++;
            int level = asInt(entry.getKey(), path);
            if (level < 1) {
                throw new AbilityConfigException(
                        "Level needs to be >= 1, was " + level + " under: " + path + " at line: " + line);
            }

            double value = asDouble(entry.getValue(), path + "." + level);
            levels.put(level, new AbilityValue(value));
        }

        return levels;
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumType, String rawValue, String path) {
        try {
            return Enum.valueOf(enumType, rawValue);
        } catch (IllegalArgumentException e) {
            throw new AbilityConfigException(
                    "Unknown Value '" + rawValue + "' for " + enumType.getSimpleName()
                            + " under: " + path + " at line: " + line
                            + " (valid Values: " + Arrays.toString(enumType.getEnumConstants()) + ")");
        }
    }

    private Object getRequired(Map<String, Object> map, String key, String path) {
        Object value = map.get(key);
        if (value == null) {
            throw new AbilityConfigException("Missing Key '" + key + "' under: " + path + " at line: " + line);
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object object, String path) {
        if (object instanceof Map<?,?> map) {
            return (Map<String, Object>) object;
        }
        throw new AbilityConfigException(
                "Expected Map (nested values) under " + path + ", but was " + describeType(object)
        );
    }

    private int asInt(Object object, String path) {
        if (object instanceof Number number) {
            return number.intValue();
        }
        throw new AbilityConfigException(
                "Expected Number (level) under " + path + " at line: " + line + ", but was " + describeType(object)
        );
    }

    private double asDouble(Object object, String path) {
        if (object instanceof Number number) {
            return number.doubleValue();
        }
        throw new AbilityConfigException(
                "Expected Number (Value) under " + path + " at line: " + line + ", but was " + describeType(object)
        );
    }

    private String describeType(Object value) {
        return value == null ? "null" : value.getClass().getSimpleName() + " (" + value + ")";
    }

    private void validateBaseline(SkillType skillType, AbilityType abilityType, NavigableMap<Integer, AbilityValue> levels) {
        if (!levels.containsKey(1)) {
            throw new AbilityConfigException(
                    "Missing Baseline-Value (Level 1) for " + skillType + "/" + abilityType
            );
        }
    }
}
