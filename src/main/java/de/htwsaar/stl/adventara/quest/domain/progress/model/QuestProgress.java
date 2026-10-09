package de.htwsaar.stl.adventara.quest.domain.progress.model;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.BlockTagObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.StructureObjective;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Key -> current Progress.
    private final Map<String, Integer> progress;

    // Objective Key -> Milestone
    private final Map<String, QuestProgressMileStone> milestones;

    public synchronized int getProgress(String objectiveKey) {
        return progress.getOrDefault(objectiveKey, 0);
    }

    public synchronized boolean increaseProgress(Objective objective, int amount) {
        if (amount <= 0 || !progress.containsKey(objective.getKey())) {
            return false;
        }

        int current = getProgress(objective.getKey());
        int added = Math.min(amount, objective.getAmount() - current);

        if (added <= 0) {
            return false;
        }

        progress.put(objective.getKey(), current + added);
        return true;
    }

    /** Applies one block snapshot to exact identities and captured tag memberships. */
    public synchronized boolean registerBlockBreak(BlockSource source, List<Objective> objectives) {
        Objects.requireNonNull(source, "source");
        return advanceMatching(objectives, objective -> switch (objective) {
            case BlockObjective block -> block.target().equals(source.key());
            case BlockTagObjective blockTag -> source.tags().contains(blockTag.tag());
            default -> false;
        });
    }

    /** Applies one kill snapshot to exact enemy identities and their optional death area. */
    public synchronized boolean registerEntityKill(
            EnemyKey source, List<Objective> objectives, WorldPosition deathPosition
    ) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(deathPosition, "deathPosition");
        return advanceMatching(objectives, objective -> objective instanceof EntityKillObjective enemy
                && enemy.matches(source, deathPosition));
    }

    /** Advances each objective for the discovered structure type exactly once. */
    public synchronized boolean registerStructureDiscovery(
            StructureType structure, List<Objective> objectives
    ) {
        Objects.requireNonNull(structure, "structure");
        return advanceMatching(objectives, objective -> objective instanceof StructureObjective discovery
                && discovery.target() == structure);
    }

    /** Visits each objective once and caps matching progress at the required amount. */
    private boolean advanceMatching(List<Objective> objectives, Predicate<Objective> matches) {
        boolean changed = false;
        for (Objective objective : objectives) {
            if (matches.test(objective) && !isDone(objective)) {
                progress.merge(objective.getKey(), 1, Integer::sum);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Sets one objective to its required amount.
     *
     * @return {@code true} when the objective progress changed
     */
    public synchronized boolean completeObjective(Objective objective) {
        if (isDone(objective)) {
            return false;
        }

        progress.put(objective.getKey(), objective.getAmount());
        return true;
    }

    public synchronized Map<String, Integer> asMap() {
        return Map.copyOf(progress);
    }

    public synchronized boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getKey()) >= o.getAmount());
    }

    public synchronized boolean isDone(Objective objective) {
        return getProgress(objective.getKey()) >= objective.getAmount();
    }

    public synchronized void updateMilestone(String objectiveKey,  QuestProgressMileStone milestone) {
        QuestProgressMileStone current = milestones.
                getOrDefault(objectiveKey, QuestProgressMileStone.NONE);

        if (milestone.getPercentage() > current.getPercentage()) {
            milestones.put(objectiveKey, milestone);
        }
    }

    public synchronized QuestProgressMileStone getMilestone(String objectiveKey) {
        return milestones.getOrDefault(objectiveKey,  QuestProgressMileStone.NONE);
    }

    public synchronized boolean hasReachedMilestone(String objectiveKey, QuestProgressMileStone milestone) {
        return getMilestone(objectiveKey).getPercentage() >= milestone.getPercentage();
    }

    public synchronized ProgressSnapshot snapshot() {
        return new ProgressSnapshot(
                Map.copyOf(progress),
                Map.copyOf(milestones)
        );
    }

    public static Map<String, Integer> asMapOrEmpty(QuestProgress progress) {
        return progress != null
                ? progress.asMap()
                : Collections.emptyMap();
    }
}
