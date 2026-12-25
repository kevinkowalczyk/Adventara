package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.events.AchievementUnlockedEvent;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.application.service.AchievementDefinitionQueryService;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.NotificationManager;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.QuestDisplayNameResolver;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationListenerCampaignTest {

    private static final UUID PLAYER_ID = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");

    @Mock
    private NotificationManager notificationManager;
    @Mock
    private NotificationFactory notificationFactory;
    private final Notification notification = new Notification.ConfiguredTitle(
            "fixture", "subject", "Fixture", NotificationPriority.NORMAL);
    @Mock
    private QuestDisplayNameResolver resolver;
    @Mock
    private ReadyQuestWelcome welcomeNotifications;

    private EventBus eventBus;
    private NotificationListener listener;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        listener = new NotificationListener(mock(DomainEventSubscriptions.class),
                notificationManager,
                notificationFactory,
                resolver,
                welcomeNotifications
        );
        eventBus.register(listener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
    }

    @Nested
    class PlayerLoaded {

        @Test
        void forwardsTheSuccessfulLoginGeneration() {
            // Arrange
            PlayerLoadedEvent event = new PlayerLoadedEvent(PLAYER_ID, 7);

            // Act
            eventBus.post(event);

            // Assert
            verify(welcomeNotifications).welcome(PLAYER_ID, 7);
        }
    }

    @Nested
    class StructureDiscovered {

        @ParameterizedTest
        @EnumSource(StructureType.class)
        void enqueuesANotificationForTheDiscoveringPlayer(StructureType structureType) {
            // Arrange
            when(notificationFactory.structureDiscovered(structureType)).thenReturn(notification);

            // Act
            eventBus.post(new StructureDiscoveredEvent(
                    PLAYER_ID, WorldId.of(UUID.randomUUID()), structureType, 42L));

            // Assert
            verify(notificationManager).enqueue(PLAYER_ID, notification);
        }
    }

    @Nested
    class AchievementUnlocked {

        @Test
        void enqueuesTheConfiguredNameAndRankOnlyForTheTransitionEvent() {
            // Arrange
            String id = "quest_expert";
            var registry = new AchievementRegistry(Map.of(
                    id, new Achievement(
                            "Quest Expert", "Complete quests", AchievementRank.GOLD,
                            new QuestRequirements.Completed(25))));
            var achievementBus = new EventBus();
            var achievementListener = new AchievementNotificationListener(mock(DomainEventSubscriptions.class),
                    notificationManager, notificationFactory,
                    new AchievementDefinitionQueryService(registry));
            achievementBus.register(achievementListener);
            try {
                when(notificationFactory.achievementUnlocked("Quest Expert",
                        AchievementRank.GOLD)).thenReturn(notification);

                // Act
                achievementBus.post(new AchievementProgressChangedEvent(PLAYER_ID, id));

                // Assert
                org.mockito.Mockito.verifyNoInteractions(notificationManager);

                // Act
                achievementBus.post(new AchievementUnlockedEvent(PLAYER_ID, id, Instant.EPOCH));

                // Assert
                verify(notificationManager).enqueue(PLAYER_ID, notification);
            } finally {
                achievementBus.unregister(achievementListener);
            }
        }
    }
}
