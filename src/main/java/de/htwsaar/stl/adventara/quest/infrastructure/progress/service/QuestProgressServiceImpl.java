package de.htwsaar.stl.adventara.quest.infrastructure.progress.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class QuestProgressServiceImpl implements QuestProgressService {

    private final QuestProgressCache cache;
    private final QuestProgressDao questProgressDao;
    private final QuestService questService;
    private final EventBus eventBus;
    private final ProgressMileStoneChecker milestoneChecker;

    @Override
    public int currentProgress(UUID player, String questKey, String objectiveKey) {
        return cache.get(player, questKey)
                .map(progress -> progress.getProgress(objectiveKey))
                .orElse(0);
    }

    @Override
    public void addObjectiveProgress(
            UUID player,
            String questKey,
            String objectiveKey,
            int amount
    ) {
        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            return;
        }

        Optional<Objective> objective = quest.getObjectives().stream()
                .filter(candidate -> candidate.getKey().equals(objectiveKey))
                .findFirst();

        if (objective.isEmpty()) {
            return;
        }

        cache.get(player, questKey).ifPresent(progress ->
            applyProgressChange(
                    player,
                    questKey,
                    quest,
                    progress,
                    () -> progress.increaseProgress(objective.get(), amount)
            )
        );
    }

    @Override
    public void deleteProgress(UUID player, String questKey) {
        cache.removeProgress(player, questKey);
        questProgressDao.removeProgress(player, questKey);
    }

    @Override
    public void createProgress(final UUID player, final String questKey) {
        Quest quest = questService.getQuest(questKey);

        Map<String, Integer> progress = new HashMap<>();
        Map<String, QuestProgressMileStone> milestones = new HashMap<>();

        for (Objective objective : quest.getObjectives()) {
            progress.put(objective.getKey(), 0);
            milestones.put(objective.getKey(), QuestProgressMileStone.NONE);
        }

        cache.put(player, questKey, new QuestProgress(progress, milestones));
    }

    @Override
    public Optional<QuestProgress> getTracker(final UUID player, final String questKey) {
        return cache.get(player, questKey);
    }

    @Override
    public Map<String, Integer> getProgress(final UUID player, final String questKey) {
        return cache.get(player, questKey)
                .map(QuestProgress::asMap)
                .orElse(Map.of());
    }

    @Override
    public Map<String, QuestProgress> getQuestProgress(UUID player) {
        return cache.getAll(player);
    }

    @Override
    public boolean isCompleted(UUID player, String questKey, String objectiveKey) {
        Map<String, QuestProgress> allProgress = getQuestProgress(player);

        QuestProgress progress = allProgress.get(questKey);

        if (progress == null) {
            return false;
        }

        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            return false;
        }

        Optional<Objective> objective = quest.getObjectives().stream()
                .filter(o -> o.getKey().equals(objectiveKey))
                .findFirst();

        return objective.filter(progress::isDone).isPresent();
    }

    @Override
    public void completeObjective(UUID player, String questKey, String objectiveKey) {
        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            log.warn(
                    "Skipping objective completion for player {} because quest definition '{}' no longer exists",
                    player,
                    questKey
            );
            return;
        }

        Optional<Objective> objective = quest.getObjectives().stream()
                .filter(candidate -> candidate.getKey().equals(objectiveKey))
                .findFirst();

        if (objective.isEmpty()) {
            log.warn(
                    "Skipping objective completion for player {} because objective '{}' does not exist in quest '{}'",
                    player,
                    objectiveKey,
                    questKey
            );
            return;
        }

        Optional<QuestProgress> progress = cache.get(player, questKey);

        if (progress.isEmpty() || progress.get().isDone(objective.get())) {
            return;
        }

        applyProgressChange(
                player,
                questKey,
                quest,
                progress.get(),
                () -> progress.get().completeObjective(objective.get())
        );
    }

    @Override
    public void handleProgress(final UUID player, final QuestTargetType target) {
        cache.getAll(player).forEach((questName, progress) ->
                updateQuestProgress(player, questName, progress, target, null)
        );
    }

    @Override
    public void handleEntityKill(UUID player, QuestTargetType target, WorldPosition deathPosition) {
        Objects.requireNonNull(deathPosition, "deathPosition");
        cache.getAll(player).forEach((questKey, progress) ->
                updateQuestProgress(player, questKey, progress, target, deathPosition)
        );
    }

    private void updateQuestProgress(
            UUID player,
            String questKey,
            QuestProgress progress,
            QuestTargetType target,
            WorldPosition position
    ) {
        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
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
                quest,
                progress,
                () -> progress.registerProgress(target, quest.getObjectives(), position)
        );
    }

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
            cache.markDirty(player);
        }

        if (changed) {
            eventBus.post(new ProgressUpdatedEvent(player, questKey));
        }

        if (!wasCompleted && isCompleted) {
            eventBus.post(new QuestReadyEvent(player, questKey));
        }
    }

    private boolean checkMilestones(UUID player, Quest quest, QuestProgress progress) {
        boolean changed = false;

        for (Objective objective : quest.getObjectives()) {
            int currentProgress = progress.getProgress(objective.getKey());
            int requiredProgress = objective.getAmount();

            Optional<QuestProgressMileStone> milestone = milestoneChecker.check(currentProgress, requiredProgress);

            if (milestone.isEmpty() || progress.hasReachedMilestone(objective.getKey(), milestone.get())) {
                continue;
            }

            progress.updateMilestone(objective.getKey(), milestone.get());
            changed = true;

            eventBus.post(new ObjectiveProgressMilestoneEvent(
                    player, quest.getId(), objective.getKey(),
                    currentProgress, requiredProgress, milestone.get()
            ));
        }

        return changed;
    }
}
