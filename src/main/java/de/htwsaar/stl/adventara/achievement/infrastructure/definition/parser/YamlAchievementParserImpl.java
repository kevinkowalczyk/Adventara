package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import java.io.InputStream;
import java.util.*;

@Component
public class YamlAchievementParserImpl implements AchievementParser {
    @Override
    public Map<String, Achievement> parse(InputStream inputStream) {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Object root = new Yaml(new SafeConstructor(options)).load(inputStream);
        if (root == null) return Map.of();
        Map<?, ?> config = mapping(root, "achievements");
        Map<?, ?> entries = mapping(config.get("achievements"), "achievements");
        Map<String, Achievement> result = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            String id = text(key, "achievement ID");
            Map<?, ?> entry = mapping(value, id);
            Map<?, ?> requirement = mapping(entry.get("requirement"), id + ".requirement");
            AchievementRequirementType type = enumeration(AchievementRequirementType.class,
                    requirement.get("type"), id + ".requirement.type");
            int amount = number(requirement.get("amount"), id + ".requirement.amount");
            if (amount <= 0) throw error(id + ".requirement.amount", "must be positive");
            String target = requirement.containsKey("target")
                    ? text(requirement.get("target"), id + ".requirement.target") : "*";
            try { type.validateTarget(target, amount); }
            catch (IllegalArgumentException exception) {
                throw error(id + ".requirement.target", exception.getMessage());
            }
            Object prerequisiteValue = entry.get("prerequisites");
            Set<String> prerequisites = new LinkedHashSet<>();
            if (prerequisiteValue != null) {
                if (!(prerequisiteValue instanceof List<?> list)) throw error(id + ".prerequisites", "must be a list");
                list.forEach(item -> prerequisites.add(text(item, id + ".prerequisites")));
            }
            result.put(id, new Achievement(text(entry.get("title"), id + ".title"),
                    text(entry.get("description"), id + ".description"),
                    entry.containsKey("category") ? text(entry.get("category"), id + ".category") : "Quests",
                    enumeration(AchievementRank.class, entry.get("rank"), id + ".rank"),
                    entry.containsKey("sort-order") ? number(entry.get("sort-order"), id + ".sort-order") : 0,
                    new AchievementRequirement(type, target, amount), prerequisites));
        });
        for (String id : result.keySet()) validatePrerequisites(id, result, new HashSet<>(), new HashSet<>());
        return Collections.unmodifiableMap(result);
    }

    private static void validatePrerequisites(String id, Map<String, Achievement> definitions,
                                              Set<String> visiting, Set<String> checked) {
        if (checked.contains(id)) return;
        if (!visiting.add(id)) throw error(id + ".prerequisites", "cycle detected");
        for (String dependency : definitions.get(id).getPrerequisites()) {
            if (!definitions.containsKey(dependency)) throw error(id + ".prerequisites", "unknown ID " + dependency);
            validatePrerequisites(dependency, definitions, visiting, checked);
        }
        visiting.remove(id);
        checked.add(id);
    }

    private static Map<?, ?> mapping(Object value, String path) {
        if (value instanceof Map<?, ?> map) return map;
        throw error(path, "must be a mapping");
    }

    private static String text(Object value, String path) {
        if (value instanceof String text && !text.isBlank()) return text;
        throw error(path, "must be a non-empty string");
    }

    private static int number(Object value, String path) {
        if (value instanceof Number number && number.doubleValue() == number.intValue()) return number.intValue();
        throw error(path, "must be an integer");
    }

    private static <E extends Enum<E>> E enumeration(Class<E> type, Object value, String path) {
        try { return Enum.valueOf(type, text(value, path)); }
        catch (IllegalArgumentException exception) { throw error(path, "unknown value " + value); }
    }

    private static YAMLException error(String path, String message) {
        return new YAMLException("Invalid achievement configuration at " + path + ": " + message);
    }
}
