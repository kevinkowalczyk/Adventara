package de.htwsaar.stl.questplugin.lifecycle;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.status.*;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QuestLifecycleService {

    private final QuestStatusService statusService;
    private final QuestProgressService progressService;
    private final QuestService questService;
    private final EventBus eventBus;

    @PostConstruct
    private void init() {
        eventBus.register(this);
    }

    @PreDestroy
    private void destroy() {
        eventBus.unregister(this);
    }

    @Subscribe
    private void onQuestReadyEvent(QuestReadyEvent event) {
        readyQuest(event.getPlayer(), event.getQuestName());
    }

    @Subscribe
    private void onQuestInteraction(QuestInteractionEvent event) {
        UUID player = event.getPlayer();
        String questName = event.getQuestName();

        QuestStatus questStatus = statusService.getQuestStatus(player, questName);

        switch (questStatus) {
            case UNLOCKED -> activateQuest(player, questName);
            case READY -> completeQuest(player, questName);
            default -> { /* do nothing */}
        }
    }

    /**
     * Player accepts quest
     *
     *  UNLOCKED -> ACTIVE
     */
    public void activateQuest(UUID player, String questName) {

        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.UNLOCKED) {
            return;
        }

        statusService.updateStatus(player,
                questName,
                QuestStatus.ACTIVE
        );

        progressService.createProgress(player,
                questName
        );

        eventBus.post(new QuestActivatedEvent(player, questName));
    }

    /**
     * Player completes requirements
     *
     *  ACTIVE -> READY
     */
    public void readyQuest(UUID player, String questName) {
        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.ACTIVE) {
            return;
        }

        statusService.updateStatus(player, questName, QuestStatus.READY);
        progressService.deleteProgress(player, questName);
    }

    /**
     * Player submits Quest
     *
     *  READY -> COMPLETED
     */
    public void completeQuest(UUID player, String questName) {
        QuestStatus current = statusService.getQuestStatus(player, questName);

        if (current != QuestStatus.READY) {
            return;
        }

        statusService.updateStatus(player, questName, QuestStatus.COMPLETED);

        eventBus.post(new QuestCompletedEvent(
                player, questService.getQuest(questName)
        ));

        unlockQuests(player);
    }

    public void unlockQuests(UUID player) {

        Set<String> completed = statusService.getQuestsWithStatus(player, QuestStatus.COMPLETED);

        statusService.getQuestsWithStatus(player, QuestStatus.LOCKED)
                .stream()
                .filter(q ->
                        completed.containsAll(
                                questService.getRequirements(q)
                        ))
                .forEach(q -> {
                            statusService.updateStatus(
                                    player,
                                    q,
                                    QuestStatus.UNLOCKED
                            );
                            eventBus.post(new QuestUnlockedEvent(player, q));
                        }
                );
    }
}