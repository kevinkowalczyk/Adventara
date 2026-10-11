package de.htwsaar.stl.adventara.quest.application.service;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.application.port.QuestProgressRepository;
import de.htwsaar.stl.adventara.quest.application.port.QuestProgressStore;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressRecorder;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.MilestonePolicy;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Tracks objective progress of active quests. Besides the public ports it offers
 * {@link #startTracking} and {@link #stopTracking} to the quest lifecycle.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestProgressService implements QuestProgressQuery, QuestProgressRecorder {

    private final QuestProgressStore store;
    private final QuestProgressRepository repository;
    private final QuestCatalogQuery catalog;
    private final DomainEventPublisher eventPublisher;

    @Override
    public int currentProgress(UUID player, String questKey, String objectiveKey) {
        return store.get(player, questKey)
                .map(progress -> progress.getProgress(objectiveKey))
                .orElse(0);
    }

    @Override
    public Map<String, Integer> progressOf(UUID player, String questKey) {
        return store.get(player, questKey)
                .map(QuestProgress::asMap)
                .orElse(Map.of());
    }

    @Override
    public Map<String, Map<String, Integer>> allProgressOf(UUID player) {
        return store.getAll(player).entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().asMap()));
    }

    @Override
    public void addDeliveryProgress(UUID player, String questKey, String objectiveKey, int amount) {
        Optional<Quest> quest = catalog.getQuest(questKey);

        if (quest.isEmpty()) {
            return;
        }

        Optional<Objective> objective = quest.get().getObjectives().stream()
                .filter(candidate -> candidate.getKey().equals(objectiveKey))
                .findFirst();

        if (objective.isEmpty()) {
            return;
        }

        store.get(player, questKey).ifPresent(progress ->
                applyProgressChange(
                        player,
                        questKey,
                        quest.get(),
                        progress,
                        () -> progress.increaseProgress(objective.get(), amount)
                )
        );
    }

    @Override
    public void onBlockBreak(UUID player, BlockSource source) {
        Objects.requireNonNull(source, "source");
        store.getAll(player).forEach((questKey, progress) ->
                updateQuestProgress(player, questKey, progress,
                        (quest, tracker) -> tracker.registerBlockBreak(source, quest.getObjectives())));
    }

    @Override
    public void onEntityKill(UUID player, EnemyKey source, WorldPosition deathPosition) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(deathPosition, "deathPosition");
        store.getAll(player).forEach((questKey, progress) ->
                updateQuestProgress(player, questKey, progress,
                        (quest, tracker) -> tracker.registerEntityKill(
                                source, quest.getObjectives(), deathPosition)));
    }

    @Override
    public void onStructureDiscovery(UUID player, StructureType structure) {
        Objects.requireNonNull(structure, "structure");
        store.getAll(player).forEach((questKey, progress) ->
                updateQuestProgress(player, questKey, progress,
                        (quest, tracker) -> tracker.registerStructureDiscovery(
                                structure, quest.getObjectives())));
    }

    /**
     * Creates an empty tracker for every objective of a quest that was just activated.
     * Unknown quests are ignored.
     */
    public void startTracking(UUID player, String questKey) {
        catalog.getQuest(questKey).ifPresent(quest -> {
            Map<String, Integer> progress = new HashMap<>();
            Map<String, QuestProgressMileStone> milestones = new HashMap<>();

            for (Objective objective : quest.getObjectives()) {
                progress.put(objective.getKey(), 0);
                milestones.put(objective.getKey(), QuestProgressMileStone.NONE);
            }

            store.put(player, questKey, new QuestProgress(progress, milestones));
        });
    }

    /**
     * Drops the tracker of a quest that is no longer active. The cache entry is removed
     * immediately; the persisted rows are deleted asynchronously by the repository.
     */
    public void stopTracking(UUID player, String questKey) {
        store.removeProgress(player, questKey);
        repository.delete(player, questKey).whenComplete((ignored, failure) -> {
            if (failure != null) {
                log.error("Could not delete persisted progress of quest {} for player {}",
                        questKey, player, failure);
            }
        });
    }

    /** Updates one tracked quest and preserves its shared dirty, milestone and readiness rules. */
    private void updateQuestProgress(UUID player, String questKey, QuestProgress progress,
                                     BiPredicate<Quest, QuestProgress> update) {
        Optional<Quest> quest = catalog.getQuest(questKey);

        if (quest.isEmpty()) {
            log.warn(
                    "Skipping progress for player {} because quest definition '{}' no longer exists",
                    player,
                    questKey
            );
            return;
        }

        applyProgressChange(
                player,
                questKey,
                quest.get(),
                progress,
                () -> update.test(quest.get(), progress)
        );
    }

    /** Publishes progress and readiness once after applying one quest-level update. */
    private void applyProgressChange(
            UUID player,
            String questKey,
            Quest quest,
            QuestProgress progress,
            BooleanSupplier update
    ) {
        boolean wasCompleted = progress.isCompleted(quest.getObjectives());
        boolean changed = update.getAsBoolean();
        boolean isCompleted = progress.isCompleted(quest.getObjectives());

        boolean milestoneChanged = checkMilestones(player, quest, progress);

        if (changed || milestoneChanged) {
            store.markDirty(player);
        }

        if (changed) {
            eventPublisher.publish(new ProgressUpdatedEvent(player, questKey));
        }

        if (!wasCompleted && isCompleted) {
            eventPublisher.publish(new QuestReadyEvent(player, questKey));
        }
    }

    /** Records newly reached milestones and publishes their notification events. */
    private boolean checkMilestones(UUID player, Quest quest, QuestProgress progress) {
        boolean changed = false;

        for (Objective objective : quest.getObjectives()) {
            int currentProgress = progress.getProgress(objective.getKey());
            int requiredProgress = objective.getAmount();

            Optional<QuestProgressMileStone> milestone =
                    MilestonePolicy.reached(currentProgress, requiredProgress);

            if (milestone.isEmpty() || progress.hasReachedMilestone(objective.getKey(), milestone.get())) {
                continue;
            }

            progress.updateMilestone(objective.getKey(), milestone.get());
            changed = true;

            eventPublisher.publish(new ObjectiveProgressMilestoneEvent(
                    player, quest.getId(), objective.getKey(),
                    currentProgress, requiredProgress, milestone.get()
            ));
        }

        return changed;
    }
}
