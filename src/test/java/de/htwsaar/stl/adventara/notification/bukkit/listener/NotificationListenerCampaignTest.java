package de.htwsaar.stl.adventara.notification.bukkit.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.achievement.domain.events.AchievementProgressChangedEvent;
import de.htwsaar.stl.adventara.achievement.domain.events.AchievementUnlockedEvent;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.definition.AchievementRank;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.QuestRequirements;
import de.htwsaar.stl.adventara.achievement.application.service.AchievementDefinitionQueryService;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.notification.application.model.Notification;
import de.htwsaar.stl.adventara.notification.application.model.NotificationPriority;
import de.htwsaar.stl.adventara.notification.application.service.NotificationFactory;
import de.htwsaar.stl.adventara.notification.application.port.inbound.ReadyQuestWelcome;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLoadedEvent;
import de.htwsaar.stl.adventara.notification.bukkit.adapter.NotificationManager;
import de.htwsaar.stl.adventara.quest.bukkit.menu.QuestDisplayNameResolver;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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

    @Test
    void playerLoaded_ShouldForwardTheSuccessfulLoginGeneration() {
        // Arrange
        PlayerLoadedEvent event = new PlayerLoadedEvent(PLAYER_ID, 7);

        // Act
        eventBus.post(event);

        // Assert
        verify(welcomeNotifications).welcome(PLAYER_ID, 7);
    }

    @ParameterizedTest
    @EnumSource(StructureType.class)
    void structureDiscovered_ShouldEnqueueNotificationForTheDiscoveringPlayer(
            StructureType structureType) {
        // Arrange
        when(notificationFactory.structureDiscovered(structureType)).thenReturn(notification);

        // Act
        eventBus.post(new StructureDiscoveredEvent(
                PLAYER_ID, UUID.randomUUID(), structureType, 42L));

        // Assert
        verify(notificationManager).enqueue(PLAYER_ID, notification);
    }

    @Test
    void achievementUnlocked_ShouldEnqueueTheConfiguredNameAndRankOnlyForTheTransitionEvent() {
        String id = "quest_expert";
        var registry = new AchievementRegistry(Map.of(
                id, new Achievement(
                        "Quest Expert", "Complete quests", AchievementRank.GOLD,
                        new QuestRequirements.Completed(25))));
        var achievementBus = new EventBus();
        var listener = new AchievementNotificationListener(mock(DomainEventSubscriptions.class),
                notificationManager, notificationFactory,
                new AchievementDefinitionQueryService(registry));
        achievementBus.register(listener);
        try {
            when(notificationFactory.achievementUnlocked("Quest Expert",
                    AchievementRank.GOLD)).thenReturn(notification);

            achievementBus.post(new AchievementProgressChangedEvent(PLAYER_ID, id));
            org.mockito.Mockito.verifyNoInteractions(notificationManager);
            achievementBus.post(new AchievementUnlockedEvent(PLAYER_ID, id, Instant.EPOCH));
            verify(notificationManager).enqueue(PLAYER_ID, notification);
        } finally {
            achievementBus.unregister(listener);
        }
    }

}
