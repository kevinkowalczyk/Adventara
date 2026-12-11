package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignActivatedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition;
import io.github.kevinkowalczyk.adventara.notification.application.model.CampaignTransition.Kind;
import io.github.kevinkowalczyk.adventara.notification.application.port.inbound.CampaignTransitionRecorder;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestActivatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestUnlockedEvent;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class CampaignTransitionNotificationListenerTest {

    private static final UUID PLAYER = UUID.fromString("34272542-9234-47e7-98cc-dd6050eb6612");
    private static final QuestId SUBJECT = QuestId.of("fixture");
    private final CampaignTransitionRecorder coordinator =
            mock(CampaignTransitionRecorder.class);
    private final EventBus eventBus = new EventBus();
    private final DomainEventSubscriptions subscriptions =
            new GreenrobotDomainEventSubscriptions(eventBus);
    private final CampaignTransitionNotificationListener listener =
            new CampaignTransitionNotificationListener(subscriptions, coordinator);

    @Nested
    class Forwarding {

        @ParameterizedTest
        @MethodSource("io.github.kevinkowalczyk.adventara.notification.bukkit.listener.CampaignTransitionNotificationListenerTest#transitions")
        void forwardsOnlyTheRecipientAndTransition(Object event, Kind kind) {
            // Arrange
            listener.registerEventHandlers();
            try {
                // Act
                eventBus.post(event);

                // Assert
                verify(coordinator).record(PLAYER, new CampaignTransition(kind, SUBJECT.value()));
            } finally {
                listener.unregisterEventHandlers();
            }
        }
    }

    @Nested
    class PlayerLeft {

        @Test
        void discardsPendingGuidance() {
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
    }

    private static Stream<Arguments> transitions() {
        return Stream.of(
                Arguments.of(new CampaignActivatedEvent(PLAYER, CampaignId.of(SUBJECT.value())), Kind.CAMPAIGN_ACTIVATED),
                Arguments.of(new CampaignAvailableEvent(PLAYER, CampaignId.of(SUBJECT.value())), Kind.CAMPAIGN_AVAILABLE),
                Arguments.of(new CampaignCompletedEvent(PLAYER, CampaignId.of(SUBJECT.value())), Kind.CAMPAIGN_COMPLETED),
                Arguments.of(new CampaignTrackingChangedEvent(PLAYER, Optional.empty(), CampaignId.of(SUBJECT.value())),
                        Kind.TRACKING_CHANGED),
                Arguments.of(new QuestActivatedEvent(PLAYER, SUBJECT), Kind.QUEST_ACTIVATED),
                Arguments.of(new QuestUnlockedEvent(PLAYER, SUBJECT), Kind.QUEST_UNLOCKED),
                Arguments.of(new QuestReadyEvent(PLAYER, SUBJECT), Kind.QUEST_READY),
                Arguments.of(new QuestCompletedEvent(PLAYER, SUBJECT), Kind.QUEST_COMPLETED));
    }
}
