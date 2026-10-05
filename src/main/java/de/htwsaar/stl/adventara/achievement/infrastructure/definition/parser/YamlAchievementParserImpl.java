package de.htwsaar.stl.adventara.achievement.infrastructure.definition.parser;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

@Component
public class YamlAchievementParserImpl implements AchievementParser {
    @Override
    public Map<String, Achievement> parse(InputStream inputStream) {
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Object root = new Yaml(new SafeConstructor(options)).load(inputStream);
        if (root == null) {
            return Map.of();
        }
        Map<?, ?> config = mapping(root, "achievements");
        Map<?, ?> entries = mapping(config.get("achievements"), "achievements");
        Map<String, Achievement> result = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            String achievementId = text(key, "achievement ID");
            result.put(achievementId,
                    parseDefinition(achievementId, mapping(value, achievementId)));
        });
        Set<String> checked = new HashSet<>();
        for (String achievementId : result.keySet()) {
            validatePrerequisites(achievementId, result, new HashSet<>(), checked);
        }
        return Collections.unmodifiableMap(result);
    }

    private static Achievement parseDefinition(String achievementId, Map<?, ?> definition) {
        String category = definition.containsKey("category")
                ? text(definition.get("category"), achievementId + ".category") : "Quests";
        int sortOrder = definition.containsKey("sort-order")
                ? number(definition.get("sort-order"), achievementId + ".sort-order") : 0;
        return new Achievement(
                text(definition.get("title"), achievementId + ".title"),
                text(definition.get("description"), achievementId + ".description"),
                category,
                enumeration(AchievementRank.class, definition.get("rank"), achievementId + ".rank"),
                sortOrder,
                parseRequirement(achievementId, definition.get("requirement")),
                parsePrerequisites(achievementId, definition.get("prerequisites")));
    }

    private static AchievementRequirement parseRequirement(String achievementId, Object value) {
        String path = achievementId + ".requirement";
        Map<?, ?> requirement = mapping(value, path);
        AchievementRequirementType type = enumeration(
                AchievementRequirementType.class, requirement.get("type"), path + ".type");
        int amount = number(requirement.get("amount"), path + ".amount");
        if (amount <= 0) {
            throw error(path + ".amount", "must be positive");
        }
        String target = requirement.containsKey("target")
                ? text(requirement.get("target"), path + ".target") : "*";
        try {
            type.validateTarget(target, amount);
        } catch (IllegalArgumentException exception) {
            throw error(path + ".target", exception.getMessage());
        }
        return new AchievementRequirement(type, target, amount);
    }

    private static Set<String> parsePrerequisites(String achievementId, Object value) {
        if (value == null) {
            return Set.of();
        }
        String path = achievementId + ".prerequisites";
        if (!(value instanceof List<?> prerequisites)) {
            throw error(path, "must be a list");
        }
        Set<String> prerequisiteIds = new LinkedHashSet<>();
        prerequisites.forEach(prerequisite -> prerequisiteIds.add(text(prerequisite, path)));
        return prerequisiteIds;
    }

    private static void validatePrerequisites(String id, Map<String, Achievement> definitions,
            Set<String> visiting, Set<String> checked) {
        if (checked.contains(id)) {
            return;
        }
        if (!visiting.add(id)) {
            throw error(id + ".prerequisites", "cycle detected");
        }
        for (String dependency : definitions.get(id).getPrerequisites()) {
            if (!definitions.containsKey(dependency)) {
                throw error(id + ".prerequisites", "unknown ID " + dependency);
            }
            validatePrerequisites(dependency, definitions, visiting, checked);
        }
        visiting.remove(id);
        checked.add(id);
    }

    private static Map<?, ?> mapping(Object value, String path) {
        if (value instanceof Map<?, ?> map) {
            return map;
        }
        throw error(path, "must be a mapping");
    }

    private static String text(Object value, String path) {
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw error(path, "must be a non-empty string");
    }

    private static int number(Object value, String path) {
        if (value instanceof Number number && number.doubleValue() == number.intValue()) {
            return number.intValue();
        }
        throw error(path, "must be an integer");
    }

    private static <E extends Enum<E>> E enumeration(Class<E> type, Object value, String path) {
        try {
            return Enum.valueOf(type, text(value, path));
        } catch (IllegalArgumentException exception) {
            throw error(path, "unknown value " + value);
        }
    }

    private static YAMLException error(String path, String message) {
        return new YAMLException("Invalid achievement configuration at " + path + ": " + message);
    }
}
