package de.htwsaar.stl.adventara.notification.bukkit.listener;

import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.application.port.inbound.AchievementDefinitionQuery;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AchievementNotificationListener {

    private final DomainEventSubscriptions eventSubscriptions;
    private final NotificationManager notifications;
    private final NotificationFactory factory;
    private final AchievementDefinitionQuery definitions;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    @Subscribe
    public void unlocked(AchievementUnlockedEvent event) {
        definitions.definition(event.achievementId()).ifPresent(definition ->
                notifications.enqueue(
                        event.player(),
                        factory.achievementUnlocked(definition.title(), definition.rank())));
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
