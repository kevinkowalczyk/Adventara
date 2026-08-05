package de.htwsaar.stl.questplugin.progress.service;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.events.progress.HandleProgressEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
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

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void destroy() {
        eventBus.unregister(this);
    }

    @Override
    public void createProgress(final UUID player, final String questName) {
        Quest quest = questService.getQuest(questName);

        Map<String, Integer> progress = new HashMap<>();

        for (Objective objective : quest.getObjectives()) {
            progress.put(objective.getTitle(), 0);
        }

        cache.put(player, questName, new QuestProgress(progress));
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
                .forEach(((name, tracker) -> {
                    Quest quest = questService.getQuest(name);
                    boolean wasCompleted = tracker.isCompleted(quest.getObjectives());

                    tracker.registerProgress(target, quest.getObjectives());

                    boolean isCompleted = tracker.isCompleted(quest.getObjectives());

                    if (!wasCompleted && isCompleted) {
                        // TODO: remove player with this quest from cache and database
                        questProgressDao.saveQuestProgress(player, quest.getName(), tracker);

                        eventBus.post(new QuestReadyEvent(
                                player,
                                name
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
    private void onHandleProgressEvent(final HandleProgressEvent event) {
        handleProgress(event.getPlayer(), event.getTargetType());
    }
}