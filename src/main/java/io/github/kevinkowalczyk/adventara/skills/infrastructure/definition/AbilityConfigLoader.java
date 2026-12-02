package io.github.kevinkowalczyk.adventara.skills.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityConfigException;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.definition.AbilityDefinition;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.reader.UnicodeReader;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

/** Parses the config for ability levels and reports errors at their YAML source lines. */
@Component
public class AbilityConfigLoader {

    private final NodeConstructor constructor = new NodeConstructor();
    private final Yaml yaml = new Yaml(constructor);

    public List<AbilityDefinition> load(InputStream is) {
        Objects.requireNonNull(is, "InputStream can't be null");

        Node rootNode = yaml.compose(new UnicodeReader(is));
        Object rawRoot = rootNode == null ? null : constructor.constructNode(rootNode);
        if (rawRoot == null) {
            throw new AbilityConfigException("Config-File is empty or couldn't be parsed");
        }

        Map<String, Object> raw = asMap(rawRoot, "root", lineOf(rootNode));
        MappingNode rootMapping = asMappingNode(rootNode, "root");
        Object skillsObject = getRequired(raw, "skills", "root", lineOf(rootNode));
        NodeTuple skillsTuple = findMappingEntry(rootMapping, "skills");
        Map<String, Object> skills = asMap(
                skillsObject, "skills", lineOf(skillsTuple.getValueNode()));
        MappingNode skillsMapping = asMappingNode(skillsTuple.getValueNode(), "skills");

        List<AbilityDefinition> definitions = new ArrayList<>();

        for (var skillEntry : skills.entrySet()) {
            NodeTuple skillTuple = findMappingEntry(skillsMapping, skillEntry.getKey());
            int skillLine = lineOf(skillTuple.getKeyNode());
            SkillType skillType = parseEnum(
                    SkillType.class, skillEntry.getKey(), "skills", skillLine);
            String skillPath = "skills." + skillEntry.getKey();
            Map<String, Object> abilities = asMap(
                    skillEntry.getValue(), skillPath, lineOf(skillTuple.getValueNode()));
            MappingNode abilitiesMapping = asMappingNode(skillTuple.getValueNode(), skillPath);

            for (var abilityEntry : abilities.entrySet()) {
                NodeTuple abilityTuple = findMappingEntry(abilitiesMapping, abilityEntry.getKey());
                int abilityLine = lineOf(abilityTuple.getKeyNode());
                AbilityType abilityType = parseEnum(
                        AbilityType.class, abilityEntry.getKey(), skillPath, abilityLine);

                String path = skillPath + "." + abilityEntry.getKey();
                Map<?, ?> rawLevels = asMap(
                        abilityEntry.getValue(), path, lineOf(abilityTuple.getValueNode()));
                MappingNode levelsMapping = asMappingNode(abilityTuple.getValueNode(), path);
                NavigableMap<Integer, AbilityValue> levels = parseLevels(
                        rawLevels, levelsMapping, path);

                int baselineLine = firstLevelLine(rawLevels, levelsMapping);
                validateBaseline(skillType, abilityType, levels, baselineLine);
                definitions.add(new AbilityDefinition(skillType, abilityType, levels));
            }
        }

        return definitions;
    }

    private NavigableMap<Integer, AbilityValue> parseLevels(
            Map<?, ?> rawLevels, MappingNode levelsMapping, String path) {
        if (rawLevels.isEmpty()) {
            throw new AbilityConfigException(
                    "No Level-Values defined under: " + path + " at line: "
                            + lineOf(levelsMapping));
        }

        NavigableMap<Integer, AbilityValue> levels = new TreeMap<>();

        for (var entry : rawLevels.entrySet()) {
            NodeTuple levelTuple = findMappingEntry(levelsMapping, entry.getKey());
            int keyLine = lineOf(levelTuple.getKeyNode());
            int level = asInt(entry.getKey(), path, keyLine);
            if (level < 1) {
                throw new AbilityConfigException(
                        "Level needs to be >= 1, was " + level + " under: " + path
                                + " at line: " + keyLine);
            }

            double value = asDouble(
                    entry.getValue(), path + "." + level, lineOf(levelTuple.getValueNode()));
            levels.put(level, new AbilityValue(value));
        }

        return levels;
    }

    private int firstLevelLine(Map<?, ?> rawLevels, MappingNode levelsMapping) {
        Object firstKey = rawLevels.keySet().iterator().next();
        NodeTuple firstLevel = findMappingEntry(levelsMapping, firstKey);
        return lineOf(firstLevel.getKeyNode());
    }

    private <T extends Enum<T>> T parseEnum(
            Class<T> enumType, String rawValue, String path, int line) {
        try {
            return Enum.valueOf(enumType, rawValue);
        } catch (IllegalArgumentException e) {
            throw new AbilityConfigException(
                    "Unknown Value '" + rawValue + "' for " + enumType.getSimpleName()
                            + " under: " + path + " at line: " + line
                            + " (valid Values: "
                            + Arrays.toString(enumType.getEnumConstants()) + ")");
        }
    }

    private Object getRequired(Map<String, Object> map, String key, String path, int line) {
        Object value = map.get(key);
        if (value == null) {
            throw new AbilityConfigException(
                    "Missing Key '" + key + "' under: " + path + " at line: " + line);
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object object, String path, int line) {
        if (object instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        throw new AbilityConfigException(
                "Expected Map (nested values) under " + path + " at line: " + line
                        + ", but was " + describeType(object));
    }

    private MappingNode asMappingNode(Node node, String path) {
        if (node instanceof MappingNode mappingNode) {
            return mappingNode;
        }
        throw new AbilityConfigException("Expected Mapping node under " + path);
    }

    private NodeTuple findMappingEntry(MappingNode mappingNode, Object key) {
        for (NodeTuple tuple : mappingNode.getValue()) {
            if (Objects.equals(constructor.constructNode(tuple.getKeyNode()), key)) {
                return tuple;
            }
        }
        throw new AbilityConfigException("Could not locate YAML mapping entry for '" + key + "'");
    }

    private int lineOf(Node node) {
        return node.getStartMark() == null ? 1 : node.getStartMark().getLine() + 1;
    }

    private int asInt(Object object, String path, int line) {
        if (object instanceof Number number) {
            return number.intValue();
        }
        throw new AbilityConfigException(
                "Expected Number (level) under " + path + " at line: " + line
                        + ", but was " + describeType(object));
    }

    private double asDouble(Object object, String path, int line) {
        if (object instanceof Number number) {
            return number.doubleValue();
        }
        throw new AbilityConfigException(
                "Expected Number (Value) under " + path + " at line: " + line
                        + ", but was " + describeType(object));
    }

    private String describeType(Object value) {
        return value == null ? "null" : value.getClass().getSimpleName() + " (" + value + ")";
    }

    private void validateBaseline(
            SkillType skillType, AbilityType abilityType,
            NavigableMap<Integer, AbilityValue> levels, int line) {
        if (!levels.containsKey(1)) {
            throw new AbilityConfigException(
                    "Missing Baseline-Value (Level 1) for " + skillType + "/" + abilityType
                            + " at line: " + line);
        }
    }

    private static final class NodeConstructor extends Constructor {

        private NodeConstructor() {
            super(new LoaderOptions());
        }

        private Object constructNode(Node node) {
            return constructDocument(node);
        }
    }
}
