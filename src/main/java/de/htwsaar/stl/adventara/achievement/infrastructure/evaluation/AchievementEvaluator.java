package de.htwsaar.stl.adventara.achievement.infrastructure.evaluation;

import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementContext;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import org.springframework.stereotype.Component;

/** Evaluates conditions and dependency cascades without accessing caches or publishing events. */
@Component
public final class AchievementEvaluator {
    private final AchievementRegistry registry;

    public AchievementEvaluator(AchievementRegistry registry) {
        this.registry = Objects.requireNonNull(registry);
    }

    /**
     * Checks prerequisites before requesting the source measurement for one condition.
     *
     * @param definition immutable achievement definition to evaluate
     * @param unlockedIds IDs already unlocked for the current player
     * @param readProgress reads a source measurement under the caller's player coordination
     * @return whether prerequisites and the achievement condition are satisfied
     */
    public boolean isSatisfied(Achievement definition, Set<String> unlockedIds,
            ToIntFunction<AchievementProgressKey> readProgress) {
        return prerequisitesMet(definition, unlockedIds)
                && definition.requirement().isMet(contextFor(
                        definition.requirement().progressKey(), readProgress));
    }

    /**
     * Evaluates affected achievements and their dependents, reading each eligible source once.
     * The caller owns player synchronization and applies each unlock immediately, including its
     * events and dirty tracking. Source and callback failures propagate to the caller.
     *
     * @param affectedIds initial achievement IDs to evaluate in the supplied order
     * @param unlockedIds live view of stored unlocks, updated by the unlock callback
     * @param readProgress reads canonical and reconciled progress without interpreting thresholds
     * @param unlock records a first unlock before this method considers its dependents
     */
    public void evaluate(Collection<String> affectedIds, Set<String> unlockedIds,
            ToIntFunction<AchievementProgressKey> readProgress, Consumer<String> unlock) {
        Queue<String> pendingIds = new ArrayDeque<>(affectedIds);
        Set<String> evaluatedIds = new HashSet<>();
        Map<AchievementProgressKey, AchievementContext> contexts = new HashMap<>();

        while (!pendingIds.isEmpty()) {
            String achievementId = pendingIds.remove();
            if (unlockedIds.contains(achievementId)) {
                continue;
            }
            Achievement definition = registry.getAchievement(achievementId).orElseThrow(
                    () -> new IllegalArgumentException("Unknown achievement: " + achievementId));
            // A blocked dependent can become eligible later in this same cascade.
            if (!prerequisitesMet(definition, unlockedIds) || !evaluatedIds.add(achievementId)) {
                continue;
            }
            AchievementRequirement requirement = definition.requirement();
            AchievementContext context = contexts.computeIfAbsent(
                    requirement.progressKey(), key -> contextFor(key, readProgress));
            if (requirement.isMet(context)) {
                unlock.accept(achievementId);
                pendingIds.addAll(registry.dependentsOf(achievementId));
            }
        }
    }

    /**
     * Checks whether all prerequisite achievement IDs have already been unlocked.
     *
     * @param definition achievement whose prerequisites are checked
     * @param unlockedIds stored unlock IDs for the current player
     * @return whether every prerequisite is present; true when none are configured
     */
    public boolean prerequisitesMet(Achievement definition, Set<String> unlockedIds) {
        return unlockedIds.containsAll(definition.prerequisites());
    }

    private static AchievementContext contextFor(AchievementProgressKey key,
            ToIntFunction<AchievementProgressKey> readProgress) {
        return new AchievementContext(Map.of(key, readProgress.applyAsInt(key)));
    }
}
