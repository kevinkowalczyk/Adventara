package de.htwsaar.stl.questplugin.service.progress;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.database.progress.QuestProgressDao;
import de.htwsaar.stl.questplugin.events.HandleProgressEvent;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.events.QuestStatusUpdatedEvent;
import de.htwsaar.stl.questplugin.events.UpdateQuestStatusEvent;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quests.progress.QuestProgress;
import de.htwsaar.stl.questplugin.quests.progress.QuestProgressTracker;
import de.htwsaar.stl.questplugin.service.quest.QuestService;
import de.htwsaar.stl.questplugin.service.status.QuestStatus;
import de.htwsaar.stl.questplugin.service.status.QuestStatusService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class QuestProgressService {

    private final QuestProgressDao questProgressDao;
    private final QuestStatusService statusService;
    private final QuestService questService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    public void acceptQuest(UUID player, Quest quest) {
            QuestProgressTracker tracker = new QuestProgressTracker(quest.getObjectives());
            questProgressDao.saveQuestProgress(player, quest.getName(), tracker);
    }

    public QuestProgressTracker getTracker(UUID player, String questName) {
        return questProgressDao.getQuestProgress(player, questName).orElse(null);
    }

    public Map<String, Integer> getProgress(final UUID player, final String questName) {
        return questProgressDao.getQuestProgress(player, questName)
                .map(QuestProgressTracker::currentProgress)
                .orElse(Map.of());
    }

    public void handleProgress(UUID player, QuestTargetType target) {

        questProgressDao.getAllQuestProgress(player)
                .forEach(((name, value) -> {
                    value.registerProgress(target);
                    if (value.isQuestCompleted()) {
                        statusService.updateStatus(player, name, QuestStatus.READY);
                    }
                }));

        // this is for testing purposes. To be removed.
        questProgressDao.getAllQuestProgress(player)
                .forEach((key, value) ->
                        System.out.println("Player progressed Quest: " + key + ", current progress: " +
                        value.currentProgress()));
    }

    @Subscribe
    private void onQuestStatusUpdate(QuestStatusUpdatedEvent event) {
        if (event.getNewStatus() == QuestStatus.ACTIVE) {
            Quest quest = questService.getQuest(event.getQuestName());
            acceptQuest(event.getPlayer(), quest);
        }
    }

    @Subscribe
    private void onHandleProgressEvent(HandleProgressEvent event) {
        handleProgress(event.getPlayer(), event.getTargetType());
    }
}
