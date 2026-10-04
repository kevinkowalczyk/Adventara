package de.htwsaar.stl.adventara.achievement.infrastructure.registry;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
public class AchievementRegistry {

    private final Map<String, Achievement> achievements;
    private final Map<de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType,
            Map<String, java.util.List<String>>> requirementIndex = new java.util.EnumMap<>(
                    de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType.class);
    private final Map<String, java.util.List<String>> dependents = new java.util.HashMap<>();

    public AchievementRegistry(Map<String, Achievement> achievements) {
        java.util.Comparator<Map.Entry<String, Achievement>> ordering = java.util.Comparator
                .comparing((Map.Entry<String, Achievement> entry) -> entry.getValue().getCategory())
                .thenComparingInt(entry -> entry.getValue().getSortOrder())
                .thenComparing(entry -> entry.getValue().getRank())
                .thenComparing(entry -> entry.getValue().getTitle())
                .thenComparing(Map.Entry::getKey);
        Map<String, Achievement> ordered = new java.util.LinkedHashMap<>();
        achievements.entrySet().stream().sorted(ordering).forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
        this.achievements = java.util.Collections.unmodifiableMap(ordered);

        this.achievements.forEach((id, definition) -> {
            var requirement = definition.getRequirement();
            requirementIndex.computeIfAbsent(requirement.getType(), ignored -> new java.util.LinkedHashMap<>())
                    .computeIfAbsent(requirement.getTarget(), ignored -> new java.util.ArrayList<>()).add(id);
            definition.getPrerequisites().forEach(prerequisite ->
                    dependents.computeIfAbsent(prerequisite, ignored -> new java.util.ArrayList<>()).add(id));
        });

        log.info(
                "Loaded {} achievements into registry",
                this.achievements.size()
        );
    }

    public Optional<Achievement> getAchievement(String achievementId) {
        return Optional.ofNullable(
                achievements.get(achievementId)
        );
    }

    public java.util.List<String> forRequirement(
            de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType type, String target) {
        var targets = requirementIndex.getOrDefault(type, Map.of());
        var affected = new java.util.ArrayList<>(targets.getOrDefault(target, java.util.List.of()));
        if (!target.equals("*")) affected.addAll(targets.getOrDefault("*", java.util.List.of()));
        return java.util.List.copyOf(affected);
    }

    public java.util.List<String> dependentsOf(String id) { return dependents.getOrDefault(id, java.util.List.of()); }

    public java.util.Set<String> getIds() { return achievements.keySet(); }

    public Collection<Achievement> getAllAchievements() {
        return achievements.values();
    }
}