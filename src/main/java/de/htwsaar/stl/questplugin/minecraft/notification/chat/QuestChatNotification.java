package de.htwsaar.stl.questplugin.minecraft.notification.chat;

import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationPriority;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class QuestChatNotification implements Notification {

    private final String questName;
    private final String objectiveTitle;
    private final int currentProgress;
    private final int requiredProgress;

    private final QuestProgressMileStone milestone;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        Component message = Component.text()
                .append(Component.text("✦ ", NamedTextColor.GOLD))
                .append(Component.text("Quest Progress", NamedTextColor.YELLOW))
                .append(Component.newline())
                .append(Component.text("  " + questName, NamedTextColor.AQUA))
                .append(Component.newline())
                .append(Component.text("  " + objectiveTitle, NamedTextColor.GRAY))
                .append(Component.newline())
                .append(Component.newline())
                .append(progressBar())
                .append(Component.newline())
                .append(Component.text(" " + milestoneMessage(), NamedTextColor.DARK_GRAY))
                .build();

        player.sendMessage(message);
    }

    private Component progressBar() {
        int percentage = (int) ((currentProgress / (double) requiredProgress) * 100);

        int filled = percentage / 10;
        int empty = 10 - filled;

        return Component.text()
                .append(Component.text("[" + "█".repeat(filled),
                        NamedTextColor.GREEN))
                .append(Component.text("░".repeat(empty) + "]",
                        NamedTextColor.DARK_GRAY))
                .append(Component.text(
                        " " + currentProgress + "/" + requiredProgress,
                        NamedTextColor.YELLOW
                ))
                .build();
    }

    private String milestoneMessage() {
        return switch (milestone) {
            case NONE -> "Didnt start yet! You'll make it.";
            case QUARTER -> "Nice start! Keep going!";
            case HALF -> "Halfway there! You're doing great!";
            case THREE_QUARTERS -> "Almost done! Keep pushing";
            case DONE -> "Objective completed!";
        };
    }

    @Override
    public long displayDuration() {
        return 0L;
    }

    @Override
    public NotificationPriority priority() {
        return notificationPriority;
    }
}