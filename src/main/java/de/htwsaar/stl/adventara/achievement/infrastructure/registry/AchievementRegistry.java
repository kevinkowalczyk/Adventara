package de.htwsaar.stl.adventara.achievement.infrastructure.registry;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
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
    private final Map<AchievementRequirementType,
            Map<String, List<String>>> requirementIndex = new EnumMap<>(
                    AchievementRequirementType.class);
    private final Map<String, List<String>> dependents = new HashMap<>();

    public AchievementRegistry(Map<String, Achievement> achievements) {
        Comparator<Map.Entry<String, Achievement>> ordering = Comparator
                .comparing((Map.Entry<String, Achievement> entry) -> entry.getValue().getCategory())
                .thenComparingInt(entry -> entry.getValue().getSortOrder())
                .thenComparing(entry -> entry.getValue().getRank())
                .thenComparing(entry -> entry.getValue().getTitle())
                .thenComparing(Map.Entry::getKey);
        Map<String, Achievement> ordered = new LinkedHashMap<>();
        achievements.entrySet().stream().sorted(ordering).forEach(entry -> ordered.put(entry.getKey(), entry.getValue()));
        this.achievements = Collections.unmodifiableMap(ordered);

        this.achievements.forEach((id, definition) -> {
            var requirement = definition.getRequirement();
            requirementIndex.computeIfAbsent(requirement.getType(), ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(requirement.getTarget(), ignored -> new ArrayList<>()).add(id);
            definition.getPrerequisites().forEach(prerequisite ->
                    dependents.computeIfAbsent(prerequisite, ignored -> new ArrayList<>()).add(id));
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

    public List<String> forRequirement(
            AchievementRequirementType type, String target) {
        var targets = requirementIndex.getOrDefault(type, Map.of());
        var affected = new ArrayList<>(targets.getOrDefault(target, List.of()));
        if (!target.equals("*")) affected.addAll(targets.getOrDefault("*", List.of()));
        return List.copyOf(affected);
    }

    public List<String> dependentsOf(String id) { return List.copyOf(dependents.getOrDefault(id, List.of())); }

    public Set<String> getIds() { return achievements.keySet(); }

    public Collection<Achievement> getAllAchievements() {
        return achievements.values();
    }
}
