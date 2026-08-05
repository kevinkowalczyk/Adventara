package de.htwsaar.stl.questplugin.minecraft.notification;

import org.bukkit.Sound;

public final class QuestNotifications {

    private QuestNotifications() {
    }

    public static NotificationMessage questCompleted(String questName) {
        return new NotificationMessage(
                "✓ Quest Completed",
                questName,
                Sound.ENTITY_PLAYER_LEVELUP
        );
    }

    public static NotificationMessage questUnlocked(String questName) {
        return new NotificationMessage(
                "✓ Quest Unlocked",
                questName,
                null
        );
    }

    public static NotificationMessage questReady(String questName) {
        return new NotificationMessage(
                "✓ Quest Ready",
                questName,
                Sound.BLOCK_NOTE_BLOCK_PLING
        );
    }

    public static NotificationMessage questActivate(String questName) {
        return new NotificationMessage(
                "✓ Quest Activated",
                questName,
                null
        );
    }
}