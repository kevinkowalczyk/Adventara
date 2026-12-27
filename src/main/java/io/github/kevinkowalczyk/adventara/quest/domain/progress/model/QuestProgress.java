package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

@RequiredArgsConstructor
public class QuestProgress {

    // Objective Key -> current Progress.
    private final Map<ObjectiveKey, Integer> progress;

    // Objective Key -> Milestone
    private final Map<ObjectiveKey, QuestProgressMileStone> milestones;

    public synchronized int getProgress(ObjectiveKey objectiveKey) {
        return progress.getOrDefault(objectiveKey, 0);
    }

    public synchronized boolean increaseProgress(Objective objective, int amount) {
        if (amount <= 0) {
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
            case EntityKillObjective ignored -> false;
            case EncounterObjective ignored -> false;
            case StructureObjective ignored -> false;
            case VisitLocationObjective ignored -> false;
            case TalkToNpcObjective ignored -> false;
            case DeliveryObjective ignored -> false;
            case CraftItemObjective ignored -> false;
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

    /** Advances each objective waiting for the completed encounter. */
    public synchronized boolean registerEncounterCompletion(
            EncounterId encounterId, List<Objective> objectives
    ) {
        Objects.requireNonNull(encounterId, "encounterId");
        return advanceMatching(objectives, objective -> objective instanceof EncounterObjective encounter
                && encounter.encounterId().equals(encounterId));
    }

    /** Advances each visit objective whose target area contains the reached position. */
    public synchronized boolean registerLocationVisit(
            WorldPosition position, List<Objective> objectives
    ) {
        Objects.requireNonNull(position, "position");
        return advanceMatching(objectives, objective -> objective instanceof VisitLocationObjective visit
                && visit.matches(position));
    }

    /** Adds crafted items to each matching objective, capped at its required amount. */
    public synchronized boolean registerItemCraft(ItemKey item, int amount, List<Objective> objectives) {
        Objects.requireNonNull(item, "item");
        if (amount <= 0) {
            return false;
        }
        boolean changed = false;
        for (Objective objective : objectives) {
            if (objective instanceof CraftItemObjective craft && craft.item().equals(item)) {
                changed |= increaseProgress(objective, amount);
            }
        }
        return changed;
    }

    /** Advances each captured talk objective for the interacted NPC exactly once. */
    public synchronized boolean registerNpcTalk(
            NpcId npcId, Set<ObjectiveKey> allowedKeys, List<Objective> objectives
    ) {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(allowedKeys, "allowedKeys");
        return advanceMatching(objectives, objective -> objective instanceof TalkToNpcObjective talk
                && talk.npcId().equals(npcId)
                && allowedKeys.contains(talk.key()));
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

    public synchronized Map<ObjectiveKey, Integer> asMap() {
        return Map.copyOf(progress);
    }

    public synchronized boolean isCompleted(List<Objective> objectives) {
        return objectives.stream()
                .allMatch(o -> getProgress(o.getKey()) >= o.getAmount());
    }

    public synchronized boolean isDone(Objective objective) {
        return getProgress(objective.getKey()) >= objective.getAmount();
    }

    public synchronized void updateMilestone(ObjectiveKey objectiveKey,  QuestProgressMileStone milestone) {
        QuestProgressMileStone current = milestones.
                getOrDefault(objectiveKey, QuestProgressMileStone.NONE);

        if (milestone.getPercentage() > current.getPercentage()) {
            milestones.put(objectiveKey, milestone);
        }
    }

    public synchronized QuestProgressMileStone getMilestone(ObjectiveKey objectiveKey) {
        return milestones.getOrDefault(objectiveKey,  QuestProgressMileStone.NONE);
    }

    public synchronized boolean hasReachedMilestone(ObjectiveKey objectiveKey, QuestProgressMileStone milestone) {
        return getMilestone(objectiveKey).getPercentage() >= milestone.getPercentage();
    }

    /** @return an independent tracker with the same progress and milestones */
    public synchronized QuestProgress copy() {
        return new QuestProgress(new HashMap<>(progress), new HashMap<>(milestones));
    }

    public synchronized ProgressSnapshot snapshot() {
        return new ProgressSnapshot(
                Map.copyOf(progress),
                Map.copyOf(milestones)
        );
    }

}
