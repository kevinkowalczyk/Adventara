package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressRecorder;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.MilestonePolicy;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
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
    private final QuestCatalogQuery catalog;
    private final DomainEventPublisher eventPublisher;

    @Override
    public int currentProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey) {
        return store.get(player, questId)
                .map(progress -> progress.getProgress(objectiveKey))
                .orElse(0);
    }

    @Override
    public Map<ObjectiveKey, Integer> progressOf(UUID player, QuestId questId) {
        return store.get(player, questId)
                .map(QuestProgress::asMap)
                .orElse(Map.of());
    }

    @Override
    public PlayerQuestProgress allProgressOf(UUID player) {
        Map<QuestId, QuestProgress> copies = store.getAll(player).quests().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().copy()));
        return new PlayerQuestProgress(player, copies);
    }

    @Override
    public void addDeliveryProgress(UUID player, QuestId questId, ObjectiveKey objectiveKey, int amount) {
        Optional<Quest> quest = catalog.getQuest(questId);

        if (quest.isEmpty()) {
            return;
        }

        Optional<Objective> objective = quest.get().objectives().stream()
                .filter(candidate -> candidate.getKey().equals(objectiveKey))
                .findFirst();

        if (objective.isEmpty()) {
            return;
        }

        store.get(player, questId).ifPresent(progress ->
                applyProgressChange(
                        player,
                        questId,
                        quest.get(),
                        progress,
                        () -> progress.increaseProgress(objective.get(), amount)
                )
        );
    }

    @Override
    public void onBlockBreak(UUID player, BlockSource source) {
        Objects.requireNonNull(source, "source");
        store.getAll(player).quests().forEach((questId, progress) ->
                updateQuestProgress(player, questId, progress,
                        (quest, tracker) -> tracker.registerBlockBreak(source, quest.objectives())));
    }

    @Override
    public void onEntityKill(UUID player, EnemyKey source, WorldPosition deathPosition) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(deathPosition, "deathPosition");
        store.getAll(player).quests().forEach((questId, progress) ->
                updateQuestProgress(player, questId, progress,
                        (quest, tracker) -> tracker.registerEntityKill(
                                source, quest.objectives(), deathPosition)));
    }

    @Override
    public void onStructureDiscovery(UUID player, StructureType structure) {
        Objects.requireNonNull(structure, "structure");
        store.getAll(player).quests().forEach((questId, progress) ->
                updateQuestProgress(player, questId, progress,
                        (quest, tracker) -> tracker.registerStructureDiscovery(
                                structure, quest.objectives())));
    }

    /**
     * Creates an empty tracker for every objective of a quest that was just activated.
     * Unknown quests are ignored.
     */
    public void startTracking(UUID player, QuestId questId) {
        catalog.getQuest(questId).ifPresent(quest -> {
            Map<ObjectiveKey, Integer> progress = new HashMap<>();
            Map<ObjectiveKey, QuestProgressMileStone> milestones = new HashMap<>();

            for (Objective objective : quest.objectives()) {
                progress.put(objective.getKey(), 0);
                milestones.put(objective.getKey(), QuestProgressMileStone.NONE);
            }

            store.put(player, questId, new QuestProgress(progress, milestones));
        });
    }

    /**
     * Drops the tracker of a quest that is no longer active. The persisted rows are deleted by
     * the next player save, ordered before any tracker that is started again for the same quest.
     */
    public void stopTracking(UUID player, QuestId questId) {
        store.removeProgress(player, questId);
    }

    /** Updates one tracked quest and preserves its shared dirty, milestone and readiness rules. */
    private void updateQuestProgress(UUID player, QuestId questId, QuestProgress progress,
                                     BiPredicate<Quest, QuestProgress> update) {
        Optional<Quest> quest = catalog.getQuest(questId);

        if (quest.isEmpty()) {
            log.warn(
                    "Skipping progress for player {} because quest definition '{}' no longer exists",
                    player,
                    questId
            );
            return;
        }

        applyProgressChange(
                player,
                questId,
                quest.get(),
                progress,
                () -> update.test(quest.get(), progress)
        );
    }

    /** Publishes progress and readiness once after applying one quest-level update. */
    private void applyProgressChange(
            UUID player,
            QuestId questId,
            Quest quest,
            QuestProgress progress,
            BooleanSupplier update
    ) {
        boolean wasCompleted = progress.isCompleted(quest.objectives());
        boolean changed = update.getAsBoolean();
        boolean isCompleted = progress.isCompleted(quest.objectives());

        boolean milestoneChanged = checkMilestones(player, quest, progress);

        if (changed || milestoneChanged) {
            store.markDirty(player);
        }

        if (changed) {
            eventPublisher.publish(new ProgressUpdatedEvent(player, questId));
        }

        if (!wasCompleted && isCompleted) {
            eventPublisher.publish(new QuestReadyEvent(player, questId));
        }
    }

    /** Records newly reached milestones and publishes their notification events. */
    private boolean checkMilestones(UUID player, Quest quest, QuestProgress progress) {
        boolean changed = false;

        for (Objective objective : quest.objectives()) {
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
                    player, quest.id(), objective.getKey(),
                    currentProgress, requiredProgress, milestone.get()
            ));
        }

        return changed;
    }
}
