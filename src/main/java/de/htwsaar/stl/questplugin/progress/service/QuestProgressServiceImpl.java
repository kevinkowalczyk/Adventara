package de.htwsaar.stl.questplugin.progress.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.questplugin.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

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
    public void handleProgress(final UUID player, final QuestTargetType target) {
        cache.getAll(player).forEach((questName, progress) ->
                updateQuestProgress(player, questName, progress, target)
        );
    }

    private void updateQuestProgress(UUID player, String questKey, QuestProgress progress, QuestTargetType target) {
        Quest quest = questService.getQuest(questKey);

        if (quest == null) {
            log.warn(
                    "Skipping progress for player {} because quest definition '{}' no longer exists",
                    player,
                    questKey
            );
            return;
        }

        boolean wasCompleted = progress.isCompleted(quest.getObjectives());
        boolean changed = progress.registerProgress(target, quest.getObjectives());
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
