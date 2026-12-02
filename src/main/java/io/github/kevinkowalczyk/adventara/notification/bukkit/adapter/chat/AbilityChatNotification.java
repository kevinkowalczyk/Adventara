package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat;

import io.github.kevinkowalczyk.adventara.GuiTextFormat;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.RenderedNotification;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValueFormat;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class AbilityChatNotification implements RenderedNotification {

    private final AbilityType abilityType;
    private final double before;
    private final double after;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        player.sendMessage(message());
    }

    public Component message() {
        AbilityValueFormat format = abilityType.getValueFormat();

        String abilityName = GuiTextFormat.formatEnumName(abilityType.name());
        String label = format.label();

        String beforeValue = format.format(before);
        String afterValue = format.format(after);

        return Component.text()
                .append(Component.text("✦ ", NamedTextColor.GOLD))
                .append(Component.text(abilityName + " upgraded", NamedTextColor.YELLOW))
                .append(Component.newline())
                .append(Component.text("  " + label + ": ", NamedTextColor.GRAY))
                .append(Component.text(beforeValue, NamedTextColor.RED))
                .append(Component.text(" → ", NamedTextColor.DARK_GRAY))
                .append(Component.text(afterValue, NamedTextColor.GREEN))
                .build();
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
