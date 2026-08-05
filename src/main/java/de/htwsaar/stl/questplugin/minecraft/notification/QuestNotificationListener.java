package de.htwsaar.stl.questplugin.minecraft.notification;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.events.PlayerLeftEvent;
import de.htwsaar.stl.questplugin.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.questplugin.events.status.QuestActivatedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestCompletedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.events.status.QuestUnlockedEvent;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestNotificationListener {

    private final NotificationManager notificationManager;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @Subscribe
    public void onPlayerLeave(PlayerLeftEvent event) {
        notificationManager.clearPlayerNotifications(
                event.getPlayer()
        );
    }

    @Subscribe
    public void onProgressHalfDone(ObjectiveProgressMilestoneEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                QuestNotifications.questHalfDone(
                        event.getQuestName(),
                        event.getObjectiveTitle(),
                        event.getCurrentProgress(),
                        event.getRequiredProgress(),
                        event.getQuestProgressMileStone())
        );
    }

    @Subscribe
    public void oneQuestReadyEvent(QuestReadyEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                QuestNotifications.questReady(
                        event.getQuestName()
                )
        );
    }

    @Subscribe
    public void onQuestCompletedEvent(QuestCompletedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                QuestNotifications.questCompleted(
                        event.getQuest().getName())
        );
    }

    @Subscribe
    public void onQuestUnlockedEvent(QuestUnlockedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                QuestNotifications.questUnlocked(
                        event.getQuestName())
        );
    }

    @Subscribe
    public void onActivateQuestEvent(QuestActivatedEvent event) {
        notificationManager.enqueue(event.getPlayer(),
                QuestNotifications.questActivate(
                        event.getQuestName())
        );
    }
}