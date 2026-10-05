package de.htwsaar.stl.adventara.achievement.infrastructure.registry;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementTarget;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AchievementRegistry {

    private final Map<String, Achievement> achievements;

    private final Map<AchievementRequirementType, Map<AchievementTarget, List<String>>>
            requirementIndex = new EnumMap<>(AchievementRequirementType.class);

    private final Map<String, List<String>> dependents = new HashMap<>();

    public AchievementRegistry(Map<String, Achievement> achievements) {
        Map<String, Achievement> orderedDefinitions = new LinkedHashMap<>();

        achievements.entrySet().stream()
                .sorted(definitionOrdering())
                .forEach(entry -> orderedDefinitions.put(entry.getKey(), entry.getValue()));

        this.achievements = Collections.unmodifiableMap(orderedDefinitions);
        this.achievements.forEach(this::indexDefinition);

        log.info("Loaded {} achievements into registry", this.achievements.size());
    }

    private static Comparator<Map.Entry<String, Achievement>> definitionOrdering() {
        return Comparator
                .comparing((Map.Entry<String, Achievement> entry) -> entry.getValue().getCategory())
                .thenComparingInt(entry -> entry.getValue().getSortOrder())
                .thenComparing(entry -> entry.getValue().getRank())
                .thenComparing(entry -> entry.getValue().getTitle())
                .thenComparing(Map.Entry::getKey);
    }

    private void indexDefinition(String achievementId, Achievement definition) {
        AchievementRequirement requirement = definition.getRequirement();
        requirementIndex.computeIfAbsent(requirement.getType(), ignored -> new LinkedHashMap<>())
                .computeIfAbsent(requirement.getTarget(), ignored -> new ArrayList<>())
                .add(achievementId);

        for (String prerequisiteId : definition.getPrerequisites()) {
            dependents.computeIfAbsent(prerequisiteId, ignored -> new ArrayList<>())
                    .add(achievementId);
        }
    }

    public Optional<Achievement> getAchievement(String achievementId) {
        return Optional.ofNullable(achievements.get(achievementId));
    }

    public List<String> forRequirement(AchievementProgressKey key) {
        Map<AchievementTarget, List<String>> targets =
                requirementIndex.getOrDefault(key.type(), Map.of());

        List<String> affectedAchievementIds = new ArrayList<>(
                targets.getOrDefault(key.target(), List.of())
        );

        if (key.supportsAggregate()) {
            affectedAchievementIds.addAll(targets.getOrDefault(AchievementTarget.All.INSTANCE,
                    List.of()));
        }

        return List.copyOf(affectedAchievementIds);
    }

    public List<String> dependentsOf(String achievementId) {
        return List.copyOf(dependents.getOrDefault(achievementId, List.of()));
    }

    public Set<String> getIds() {
        return achievements.keySet();
    }

    public Collection<Achievement> getAllAchievements() {
        return achievements.values();
    }
}
