package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementUnlockedEvent;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementDefinitionQuery;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.NotificationManager;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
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
