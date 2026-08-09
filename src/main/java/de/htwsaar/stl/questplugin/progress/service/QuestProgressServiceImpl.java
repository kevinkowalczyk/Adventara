package de.htwsaar.stl.questplugin.progress.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.events.progress.EntityKillEvent;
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
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestProgressServiceImpl implements QuestProgressService {

    private final QuestProgressCache cache;
    private final QuestProgressDao questProgressDao;
    private final QuestService questService;
    private final EventBus eventBus;
    private final ProgressMileStoneChecker milestoneChecker;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void destroy() {
        eventBus.unregister(this);
    }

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
    public QuestProgress getTracker(final UUID player, final String questName) {
        return cache.get(player, questName).orElse(null);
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

        cache.getAll(player)
                .forEach(((questName, progress) -> {
                    Quest quest = questService.getQuest(questName);

                    boolean wasCompleted = progress.isCompleted(quest.getObjectives());

                    boolean changed = progress.registerProgress(target, quest.getObjectives());

                    boolean isCompleted = progress.isCompleted(quest.getObjectives());

                    for (Objective objective : quest.getObjectives()) {
                        int currentProgress = progress.getProgress(objective.getTitle());
                        int requiredProgress = objective.getAmount();

                        milestoneChecker.check(currentProgress, requiredProgress)
                                .ifPresent(milestone -> {

                                    if (!progress.hasReachedMilestone(objective.getTitle(), milestone)) {
                                        progress.updateMilestone(
                                                objective.getTitle(),
                                                milestone
                                        );

                                        eventBus.post(
                                                new ObjectiveProgressMilestoneEvent(
                                                        player,
                                                        quest.getName(),
                                                        objective.getTitle(),
                                                        currentProgress,
                                                        requiredProgress,
                                                        milestone
                                                )
                                        );
                                    }
                                });
                    }

                    if (changed) {
                        eventBus.post(new ProgressUpdatedEvent(
                                player,
                                questName
                        ));
                    }

                    if (!wasCompleted && isCompleted) {
                        eventBus.post(new QuestReadyEvent(
                                        player,
                                        questName
                                )
                        );
                    }
                }));
    }

    @Override
    public void saveAll() {
        cache.getAllCached().forEach((player, progressByQuest) ->
                progressByQuest.forEach((questName, progress) ->
                        questProgressDao.saveQuestProgress(player, questName, progress)));
    }

    @Override
    public void removePlayerAndSave(UUID player) {
        Map<String, QuestProgress> progress = cache.remove(player);

        if (progress == null) {
            return;
        }

        progress.forEach((questName, questProgress) ->
                questProgressDao.saveQuestProgress(player, questName, questProgress));
    }

    @Override
    public void loadPlayer(UUID player) {
        Map<String, QuestProgress> loaded = questProgressDao.getActiveQuestProgress(player);
        cache.putAll(player, loaded);
    }

    @Subscribe
    private void onEntityKillEvent(final EntityKillEvent event) {
        event.getTargetType().ifPresent(questTargetType ->
            handleProgress(event.getPlayer(), questTargetType)
        );
    }

    @Subscribe
    private void onBlockBrokeEvent(final BlockBrokenEvent event) {
        event.getTargetType().ifPresent(targetType ->
            handleProgress(event.getPlayer(), targetType)
        );
    }
}