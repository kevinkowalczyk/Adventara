package de.htwsaar.stl.adventara.notification.bukkit.listener;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.notification.application.model.CampaignTransition;
import de.htwsaar.stl.adventara.notification.application.model.CampaignTransition.Kind;
import de.htwsaar.stl.adventara.notification.application.port.inbound.CampaignTransitionNotificationPort;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestActivatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestUnlockedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CampaignTransitionNotificationListenerTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private static final String SUBJECT = "fixture";
    private final CampaignTransitionNotificationPort coordinator =
            mock(CampaignTransitionNotificationPort.class);
    private final EventBus eventBus = new EventBus();
    private final DomainEventSubscriptions subscriptions =
            new GreenrobotDomainEventSubscriptions(eventBus);
    private final CampaignTransitionNotificationListener listener =
            new CampaignTransitionNotificationListener(subscriptions, coordinator);

    @ParameterizedTest
    @MethodSource("transitions")
    void lifecycleEvent_ShouldForwardOnlyTheRecipientAndTransition(Object event, Kind kind) {
        // Arrange
        listener.registerEventHandlers();
        try {
            // Act
            eventBus.post(event);

            // Assert
            verify(coordinator).record(PLAYER, new CampaignTransition(kind, SUBJECT));
        } finally {
            listener.unregisterEventHandlers();
        }
    }

    @Test
    void playerLeft_ShouldDiscardPendingGuidance() {
        // Arrange
        listener.registerEventHandlers();
        try {
            // Act
            eventBus.post(new PlayerLeftEvent(PLAYER));

            // Assert
            verify(coordinator).logout(PLAYER);
        } finally {
            listener.unregisterEventHandlers();
        }
    }

    private static Stream<Arguments> transitions() {
        Quest quest = new Quest();
        quest.setId(SUBJECT);
        return Stream.of(
                Arguments.of(new CampaignActivatedEvent(PLAYER, SUBJECT), Kind.CAMPAIGN_ACTIVATED),
                Arguments.of(new CampaignAvailableEvent(PLAYER, SUBJECT), Kind.CAMPAIGN_AVAILABLE),
                Arguments.of(new CampaignCompletedEvent(PLAYER, SUBJECT), Kind.CAMPAIGN_COMPLETED),
                Arguments.of(new CampaignTrackingChangedEvent(PLAYER, Optional.empty(), SUBJECT),
                        Kind.TRACKING_CHANGED),
                Arguments.of(new QuestActivatedEvent(PLAYER, SUBJECT), Kind.QUEST_ACTIVATED),
                Arguments.of(new QuestUnlockedEvent(PLAYER, SUBJECT), Kind.QUEST_UNLOCKED),
                Arguments.of(new QuestReadyEvent(PLAYER, SUBJECT), Kind.QUEST_READY),
                Arguments.of(new QuestCompletedEvent(PLAYER, quest), Kind.QUEST_COMPLETED));
    }
}
