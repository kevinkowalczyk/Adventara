package de.htwsaar.stl.adventara.notification.bukkit.listener;

import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationManager;
import de.htwsaar.stl.adventara.notification.bukkit.factory.NotificationFactory;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementNotificationListener {
    private final NotificationManager notifications;
    private final NotificationFactory factory;
    private final AchievementRegistry definitions;
    private final EventBus events;

    @PostConstruct public void init() { events.register(this); }
    @PreDestroy public void destroy() { events.unregister(this); }

    @Subscribe public void unlocked(AchievementUnlockedEvent event) {
        definitions.getAchievement(event.achievementId()).ifPresent(definition ->
                notifications.enqueue(event.player(), factory.achievementUnlocked(definition.getTitle(), definition.getRank())));
    }
}
