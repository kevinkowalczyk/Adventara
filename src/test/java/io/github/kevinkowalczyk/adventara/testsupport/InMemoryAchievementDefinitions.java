package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementDefinitionSource;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Small deterministic definition catalogue for application read-model tests. */
public final class InMemoryAchievementDefinitions implements AchievementDefinitionSource {
    private final Map<String, Achievement> entries = new LinkedHashMap<>();

    public void put(String id, Achievement achievement) { entries.put(id, achievement); }

    @Override
    public Optional<Achievement> getAchievement(String id) {
        return Optional.ofNullable(entries.get(id));
    }

    @Override
    public List<String> dependentsOf(String id) {
        return entries.entrySet().stream()
                .filter(entry -> entry.getValue().prerequisites().contains(id))
                .map(Map.Entry::getKey).toList();
    }

    @Override
    public List<String> forRequirement(AchievementProgressKey key) {
        return entries.entrySet().stream()
                .filter(entry -> entry.getValue().requirement().progressKey().equals(key))
                .map(Map.Entry::getKey).toList();
    }

    @Override
    public Set<String> getIds() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(entries.keySet()));
    }

    @Override
    public Collection<Achievement> getAllAchievements() {
        return List.copyOf(entries.values());
    }
}
