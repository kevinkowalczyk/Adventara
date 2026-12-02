package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.RenderedNotification;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class QuestChatNotification implements RenderedNotification {

    private static final int PROGRESS_BAR_WIDTH = 10;

    private final String questName;
    private final String objectiveTitle;
    private final int currentProgress;
    private final int requiredProgress;
    private final QuestProgressMileStone milestone;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        player.sendMessage(message());
    }

    public Component message() {
        return Component.text()
                .append(Component.text("✦ ", NamedTextColor.GOLD))
                .append(Component.text(questName, NamedTextColor.AQUA))
                .append(Component.text(" · Quest progress", NamedTextColor.GRAY))
                .append(Component.newline())
                .append(Component.text("  " + objectiveTitle, NamedTextColor.WHITE))
                .append(Component.newline())
                .append(Component.text("  "))
                .append(progressBar())
                .append(Component.newline())
                .append(Component.text("  " + milestoneMessage(), NamedTextColor.GRAY))
                .build();
    }

    private Component progressBar() {
        double ratio = requiredProgress <= 0 ? 0 : currentProgress / (double) requiredProgress;
        ratio = Math.clamp(ratio, 0, 1);
        int filled = (int) (ratio * PROGRESS_BAR_WIDTH);
        int percentage = (int) (ratio * 100);

        return Component.text()
                .append(Component.text("█".repeat(filled), NamedTextColor.GREEN))
                .append(Component.text("░".repeat(PROGRESS_BAR_WIDTH - filled), NamedTextColor.DARK_GRAY))
                .append(Component.text(" " + Math.max(0, currentProgress) + "/"
                        + Math.max(0, requiredProgress), NamedTextColor.YELLOW))
                .append(Component.text(" · " + percentage + "%", NamedTextColor.GRAY))
                .build();
    }

    private String milestoneMessage() {
        return switch (milestone) {
            case NONE -> "Ready when you are.";
            case QUARTER -> "A quarter completed.";
            case HALF -> "Halfway there.";
            case THREE_QUARTERS -> "Almost there.";
            case DONE -> "Objective completed!";
        };
    }

    @Override
    public Duration displayDuration() {
        return Duration.ofMillis(350);
    }

    @Override
    public NotificationPriority priority() {
        return notificationPriority;
    }
}
