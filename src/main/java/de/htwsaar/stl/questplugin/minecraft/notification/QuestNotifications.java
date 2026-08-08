package de.htwsaar.stl.questplugin.minecraft.notification;

import de.htwsaar.stl.questplugin.minecraft.notification.chat.ChatNotification;
import de.htwsaar.stl.questplugin.minecraft.notification.messages.MessageService;
import de.htwsaar.stl.questplugin.minecraft.notification.title.TitleNotification;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class QuestNotifications {

    private final MessageService messageService;

    public Notification questCompleted(String questName) {
        return titleNotification("quest-completed", questName, NotificationPriority.HIGH);
    }

    public Notification questUnlocked(String questName) {
        return titleNotification("quest-unlocked", questName, NotificationPriority.NORMAL);
    }

    public Notification questReady(String questName) {
        return titleNotification("quest-ready", questName,  NotificationPriority.HIGH);
    }

    public Notification questActivate(String questName) {
        return titleNotification("quest-activate", questName, NotificationPriority.NORMAL);
    }

    public Notification milestoneReached(String questName, String objectiveTitle, int currentProgress,
                                         int requiredProgress, QuestProgressMileStone milestone) {
        return new ChatNotification(
                questName, objectiveTitle, currentProgress, requiredProgress, milestone, NotificationPriority.LOW
        );
    }

    private Notification titleNotification(String key, String questName, NotificationPriority priority) {
        String path = "notifications." + key + ".";

        TagResolver quest = Placeholder.unparsed("quest", questName);

        return new TitleNotification(
                messageService.getMessage(path + "title", quest),
                messageService.getMessage(path + "subtitle", quest),
                messageService.getSound(path + "sound.type"),
                messageService.getFloat(path + "sound.volume", 0.5f),
                messageService.getFloat(path + "sound.pitch", 1.0f),
                priority
        );
    }
}