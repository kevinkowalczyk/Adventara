package io.github.kevinkowalczyk.adventara.notification.bukkit.listener;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartAnsweredEvent;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationFactory;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.NotificationManager;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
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
class EncounterNotificationListenerTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();
    private static final String ENCOUNTER_ID = "farmer_rescue";

    @Mock
    private NotificationManager notifications;
    @Mock
    private NotificationFactory factory;
    private final Notification notification = new Notification.ConfiguredTitle(
            "encounter-completed", "encounter", ENCOUNTER_ID, NotificationPriority.HIGH);

    private final EventBus events = new EventBus();
    private final PlayerLoadCoordinator playerLoads = new PlayerLoadCoordinator();
    private EncounterNotificationListener listener;

    private PlayerLoadCoordinator.Session login;

    @BeforeEach
    void setUp() {
        login = PlayerLogins.join(playerLoads, PLAYER_ID);
        listener = new EncounterNotificationListener(mock(DomainEventSubscriptions.class),
                notifications, factory, playerLoads);
        events.register(listener);
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
    }

    @Nested
    class Finished {

        @ParameterizedTest
        @EnumSource(EncounterOutcome.class)
        void enqueuesANotificationForTheOriginatingLogin(EncounterOutcome outcome) {
            // Arrange
            when(factory.encounterFinished(ENCOUNTER_ID, outcome)).thenReturn(notification);
            var event = finished(outcome);

            // Act
            events.post(event);

            // Assert
            verify(notifications).enqueue(PLAYER_ID, notification);
        }

        @Test
        void ignoresAnOfflinePlayer() {
            // Arrange
            var event = finished(EncounterOutcome.FAILED);
            PlayerLogins.leave(playerLoads, PLAYER_ID);

            // Act
            events.post(event);

            // Assert
            verifyNoInteractions(notifications, factory);
        }

        @Test
        void ignoresResultsFromAnEarlierLogin() {
            // Arrange
            var event = finished(EncounterOutcome.COMPLETED);
            PlayerLogins.join(playerLoads, PLAYER_ID);

            // Act
            events.post(event);

            // Assert
            verifyNoInteractions(notifications, factory);
        }
    }

    @Nested
    class StartAnswered {

        @Test
        void enqueuesTheStartFeedbackNotification() {
            // Arrange
            Notification feedback = new Notification.EncounterStartFeedback(EncounterStartResult.STARTED);
            when(factory.encounterStartFeedback(EncounterStartResult.STARTED)).thenReturn(feedback);

            // Act
            events.post(new EncounterStartAnsweredEvent(PLAYER_ID, EncounterStartResult.STARTED));

            // Assert
            verify(notifications).enqueue(PLAYER_ID, feedback);
        }
    }

    /** Creates a result belonging to the login under test. */
    private EncounterFinishedEvent finished(EncounterOutcome outcome) {
        return new EncounterFinishedEvent(UUID.randomUUID(), PLAYER_ID, EncounterId.of(ENCOUNTER_ID),
                login.generation(), outcome);
    }
}
