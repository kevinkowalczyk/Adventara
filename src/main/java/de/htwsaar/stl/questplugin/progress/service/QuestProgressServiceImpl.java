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
    public void deleteProgress(UUID player, String questName) {
        cache.removeProgress(player, questName);
        questProgressDao.removeProgress(player, questName);
    }

    @Override
    public void createProgress(final UUID player, final String questName) {
        Quest quest = questService.getQuest(questName);

        Map<String, Integer> progress = new HashMap<>();
        Map<String, QuestProgressMileStone> milestones = new HashMap<>();

        for (Objective objective : quest.getObjectives()) {
            progress.put(objective.getTitle(), 0);
            milestones.put(objective.getTitle(), QuestProgressMileStone.NONE);
        }

        cache.put(player, questName, new QuestProgress(progress, milestones));
    }

    @Override
    public Optional<QuestProgress> getTracker(final UUID player, final String questName) {
        return cache.get(player, questName);
    }

    @Override
    public Map<String, Integer> getProgress(final UUID player, final String questName) {
        return cache.get(player, questName)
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

    private void updateQuestProgress(UUID player, String questName, QuestProgress progress, QuestTargetType target) {
        Quest quest = questService.getQuest(questName);

        if (quest == null) {
            log.warn(
                    "Skipping progress for player {} because quest definition '{}' no longer exists",
                    player,
                    questName
            );
            log.info(
                    "Look into /"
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
            eventBus.post(new ProgressUpdatedEvent(player, questName));
        }

        if (!wasCompleted && isCompleted) {
            eventBus.post(new QuestReadyEvent(player, questName));
        }
    }

    private boolean checkMilestones(UUID player, Quest quest, QuestProgress progress) {
        boolean changed = false;

        for (Objective objective : quest.getObjectives()) {
            int currentProgress = progress.getProgress(objective.getTitle());
            int requiredProgress = objective.getAmount();

            Optional<QuestProgressMileStone> milestone = milestoneChecker.check(currentProgress, requiredProgress);
            if (milestone.isEmpty() || progress.hasReachedMilestone(objective.getTitle(), milestone.get())) {
                continue;
            }

            progress.updateMilestone(objective.getTitle(), milestone.get());
            changed = true;

            eventBus.post(new ObjectiveProgressMilestoneEvent(
                    player, quest.getName(), objective.getTitle(),
                    currentProgress, requiredProgress, milestone.get()
            ));
        }

        return changed;
    }
}
