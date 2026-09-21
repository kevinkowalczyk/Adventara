package de.htwsaar.stl.questplugin.minecraft.notification.chat;

import de.htwsaar.stl.questplugin.GuiTextFormat;
import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationPriority;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValueFormat;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class AbilityChatNotification implements Notification {

    private final AbilityType abilityType;
    private final double before;
    private final double after;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        AbilityValueFormat format = abilityType.getValueFormat();

        String abilityName = GuiTextFormat.formatEnumName(abilityType.name());
        String label = format.label();

        String beforeValue = format.format(before);
        String afterValue = format.format(after);

        Component message = Component.text()
                .append(Component.text("✦ ", NamedTextColor.GOLD))
                .append(Component.text("Ability Upgraded", NamedTextColor.YELLOW))
                .append(Component.newline())
                .append(Component.text(abilityName, NamedTextColor.WHITE))
                .append(Component.newline())
                .append(Component.text(label + ": ", NamedTextColor.GRAY))
                .append(Component.text(beforeValue, NamedTextColor.RED))
                .append(Component.text(" → ", NamedTextColor.DARK_GRAY))
                .append(Component.text(afterValue, NamedTextColor.GREEN))
                .build();

        player.sendMessage(message);
    }

    @Override
    public long displayDuration() {
        return 0;
    }

    @Override
    public NotificationPriority priority() {
        return notificationPriority;
    }
}