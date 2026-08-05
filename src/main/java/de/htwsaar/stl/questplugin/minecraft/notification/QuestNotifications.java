package de.htwsaar.stl.questplugin.minecraft.notification;

import de.htwsaar.stl.questplugin.minecraft.notification.chat.ChatNotification;
import de.htwsaar.stl.questplugin.minecraft.notification.title.TitleNotification;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import org.bukkit.Sound;

public final class QuestNotifications {

    private QuestNotifications() {
    }

    public static Notification questCompleted(String questName) {
        return new TitleNotification(
                "✓ Quest Completed",
                questName,
                Sound.ENTITY_PLAYER_LEVELUP
        );
    }

    public static Notification questUnlocked(String questName) {
        return new TitleNotification(
                "✓ Quest Unlocked",
                questName,
                null
        );
    }

    public static Notification questReady(String questName) {
        return new TitleNotification(
                "✓ Quest Ready",
                questName,
                Sound.BLOCK_NOTE_BLOCK_PLING
        );
    }

    public static Notification questActivate(String questName) {
        return new TitleNotification(
                "✓ Quest Activated",
                questName,
                null
        );
    }

    public static Notification questHalfDone(String questName, String objectiveTitle, int currentProgress, int requiredProgress, QuestProgressMileStone milestone) {
        return new ChatNotification(
                questName, objectiveTitle, currentProgress, requiredProgress, milestone
        );
    }
}