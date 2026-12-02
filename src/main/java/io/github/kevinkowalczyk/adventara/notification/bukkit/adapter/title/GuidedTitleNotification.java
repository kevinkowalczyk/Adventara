package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.RenderedNotification;
import java.time.Duration;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Sends one configured transition title and its concise next-step chat hint together. */
public final class GuidedTitleNotification implements RenderedNotification {

    private final TitleNotification title;
    private final String guidance;

    /**
     * Creates a transition output that preserves the configured title and its separate hint.
     *
     * @param title configured title and subtitle to show
     * @param guidance concise next action shown in chat at the same delivery time
     */
    public GuidedTitleNotification(TitleNotification title, String guidance) {
        this.title = Objects.requireNonNull(title, "title");
        this.guidance = Objects.requireNonNull(guidance, "guidance");
    }

    @Override
    public void send(Player player) {
        title.send(player);
        player.sendMessage(Component.text("Hint: ", NamedTextColor.GOLD)
                .append(Component.text(guidance, NamedTextColor.AQUA)));
    }

    @Override
    public Duration displayDuration() {
        return title.displayDuration();
    }

    @Override
    public NotificationPriority priority() {
        return title.priority();
    }

    /** Exposes the literal guidance for presentation-level regression checks. */
    public String guidance() {
        return guidance;
    }
}
