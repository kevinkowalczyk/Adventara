package de.htwsaar.stl.questplugin.minecraft.notification.chat;

import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import de.htwsaar.stl.questplugin.minecraft.notification.NotificationPriority;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class AbilityChatNotification implements Notification {

    private final AbilityType abilityType;
    private final double before;
    private final double after;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {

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
