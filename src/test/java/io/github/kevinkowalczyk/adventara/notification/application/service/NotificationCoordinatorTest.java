package io.github.kevinkowalczyk.adventara.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationSession;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationCoordinatorTest {

    private final UUID playerId = UUID.randomUUID();
    private final List<Notification> delivered = new ArrayList<>();
    private NotificationCoordinatorService coordinator;
    private boolean inRecipientContext;
    private NotificationDeliveryResult result = NotificationDeliveryResult.DELIVERED;
    private boolean failDelivery;
    private boolean clearAndRejoinDuringDelivery;
    private NotificationSession rejoinedSession;

    @BeforeEach
    void setUp() {
        coordinator = new NotificationCoordinatorService((recipient, notification) -> {
            assertThat(inRecipientContext).isTrue();
            if (clearAndRejoinDuringDelivery) {
                clearAndRejoinDuringDelivery = false;
                coordinator.clearPlayerNotifications(recipient);
                rejoinedSession = coordinator.enqueue(
                        recipient,
                        this.notification("rejoined-during-send", NotificationPriority.NORMAL))
                        .orElseThrow();
            }
            if (failDelivery) {
                throw new IllegalStateException("delivery failed");
            }
            if (result == NotificationDeliveryResult.DELIVERED) {
                delivered.add(notification);
            }
            return result;
        });
    }

    @Nested
    class DeliverNext {

        @Test
        void choosesPriorityAfterBurstAndReturnsTitleTimePlusGap() {
            // Arrange
            Notification normal = notification("normal", NotificationPriority.NORMAL);
            Notification high = notification("high", NotificationPriority.HIGH);
            Notification low = notification("low", NotificationPriority.LOW);
            NotificationSession session = coordinator.enqueue(playerId, normal).orElseThrow();

            // Act
            Optional<NotificationSession> joinedSession = coordinator.enqueue(playerId, high);
            Optional<NotificationSession> queuedSession = coordinator.enqueue(playerId, low);
            List<Optional<Duration>> delays = List.of(
                    deliver(playerId, session),
                    deliver(playerId, session),
                    deliver(playerId, session));

            // Assert
            assertThat(joinedSession).isEmpty();
            assertThat(queuedSession).isEmpty();
            assertThat(delays).containsOnly(Optional.of(Duration.ofMillis(2600)));
            assertThat(delivered).containsExactly(high, normal, low);
        }

        @Test
        void reservesItsDisplayTimePlusGapForAChatNotification() {
            // Arrange
            Notification chat = new Notification.AbilityUpgrade(AbilityType.DOUBLE_DROP_CHANCE, 1, 2);
            NotificationSession session = coordinator.enqueue(playerId, chat).orElseThrow();

            // Act
            Optional<Duration> delay = deliver(playerId, session);
            Optional<Duration> drained = deliver(playerId, session);

            // Assert
            assertThat(delay).contains(Duration.ofMillis(550));
            assertThat(drained).isEmpty();
            assertThat(delivered).containsExactly(chat);
        }

        @Test
        void continuesAfterTheReservedDurationAndGapWhenDeliveryFails() {
            // Arrange
            NotificationSession session = coordinator.enqueue(
                    playerId, notification("failed", NotificationPriority.HIGH)).orElseThrow();
            coordinator.enqueue(playerId, notification("next", NotificationPriority.NORMAL));
            failDelivery = true;

            // Act
            Optional<Duration> failedDelay = deliver(playerId, session);
            boolean nothingWasDelivered = delivered.isEmpty();
            failDelivery = false;
            Optional<Duration> nextDelay = deliver(playerId, session);

            // Assert
            assertThat(failedDelay).contains(Duration.ofMillis(2600));
            assertThat(nothingWasDelivered).isTrue();
            assertThat(nextDelay).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("next");
        }

        @Test
        void keepsTheDelayAndContinuesWithoutRetryingWhenTheSenderReturnsFailed() {
            // Arrange
            Notification failed = notification("failed-result", NotificationPriority.HIGH);
            Notification next = notification("next", NotificationPriority.NORMAL);
            NotificationSession session = coordinator.enqueue(playerId, failed).orElseThrow();
            coordinator.enqueue(playerId, next);
            result = NotificationDeliveryResult.FAILED;

            // Act
            Optional<Duration> failedDelay = deliver(playerId, session);
            result = NotificationDeliveryResult.DELIVERED;
            Optional<Duration> nextDelay = deliver(playerId, session);

            // Assert
            assertThat(failedDelay).contains(Duration.ofMillis(2600));
            assertThat(nextDelay).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("next");
        }
    }

    @Nested
    class StaleSessions {

        @Test
        void discardsTheSequenceAndAllowsANewLoginSessionWhenRecipientUnavailable() {
            // Arrange
            NotificationSession oldSession = coordinator.enqueue(
                    playerId, notification("old", NotificationPriority.NORMAL)).orElseThrow();
            coordinator.enqueue(playerId, notification("discarded", NotificationPriority.HIGH));
            result = NotificationDeliveryResult.UNAVAILABLE;

            // Act
            Optional<Duration> unavailable = deliver(playerId, oldSession);
            boolean oldSessionCurrent = coordinator.isCurrent(playerId, oldSession);

            result = NotificationDeliveryResult.DELIVERED;
            NotificationSession newSession = coordinator.enqueue(
                    playerId, notification("rejoined", NotificationPriority.NORMAL)).orElseThrow();
            Optional<Duration> newSessionDelivery = deliver(playerId, newSession);

            // Assert
            assertThat(unavailable).isEmpty();
            assertThat(oldSessionCurrent).isFalse();
            assertThat(newSession).isNotEqualTo(oldSession);
            assertThat(newSessionDelivery).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("rejoined");
        }

        @Test
        void callbacksDoNotDrainOrDiscardTheRejoinedPlayersQueue() {
            // Arrange
            NotificationSession oldSession = coordinator.enqueue(
                    playerId, notification("old", NotificationPriority.NORMAL)).orElseThrow();
            Optional<Duration> firstDelay = deliver(playerId, oldSession);
            TestTaskHandle continuation = new TestTaskHandle();
            coordinator.attachContinuation(playerId, oldSession, continuation);

            // Act
            coordinator.clearPlayerNotifications(playerId);
            NotificationSession newSession = coordinator.enqueue(
                    playerId, notification("new", NotificationPriority.NORMAL)).orElseThrow();
            Optional<Duration> oldDelivery = deliver(playerId, oldSession);
            coordinator.discard(playerId, oldSession);
            boolean newSessionCurrent = coordinator.isCurrent(playerId, newSession);
            Optional<Duration> newDelivery = deliver(playerId, newSession);

            // Assert
            assertThat(firstDelay).contains(Duration.ofMillis(2600));
            assertThat(continuation.cancelled).isTrue();
            assertThat(oldDelivery).isEmpty();
            assertThat(newSessionCurrent).isTrue();
            assertThat(newDelivery).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("old", "new");
        }

        @Test
        void keepsEveryPriorSessionStaleAcrossRepeatedLogoutAndLogin() {
            // Arrange
            List<NotificationSession> sessions = new ArrayList<>();
            for (int login = 0; login < 3; login++) {
                NotificationSession session = coordinator.enqueue(
                        playerId, notification("login-" + login, NotificationPriority.NORMAL))
                        .orElseThrow();
                sessions.add(session);
                coordinator.clearPlayerNotifications(playerId);
            }
            NotificationSession current = coordinator.enqueue(
                    playerId, notification("current", NotificationPriority.NORMAL)).orElseThrow();

            // Act
            List<Optional<Duration>> staleResults = sessions.stream()
                    .map(session -> deliver(playerId, session))
                    .toList();
            boolean currentSessionValid = coordinator.isCurrent(playerId, current);
            Optional<Duration> currentResult = deliver(playerId, current);

            // Assert
            assertThat(staleResults).containsOnly(Optional.empty());
            assertThat(currentSessionValid).isTrue();
            assertThat(currentResult).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("current");
        }

        @Test
        void reentrantLogoutAndRejoinDuringSendDoesNotContinueOrClearTheNewSession() {
            // Arrange
            NotificationSession oldSession = coordinator.enqueue(
                    playerId, notification("old", NotificationPriority.NORMAL)).orElseThrow();
            clearAndRejoinDuringDelivery = true;

            // Act
            Optional<Duration> oldDelay = deliver(playerId, oldSession);
            boolean rejoinedSessionCurrent = coordinator.isCurrent(playerId, rejoinedSession);
            Optional<Duration> rejoinedDelay = deliver(playerId, rejoinedSession);

            // Assert
            assertThat(oldDelay).isEmpty();
            assertThat(rejoinedSessionCurrent).isTrue();
            assertThat(rejoinedDelay).contains(Duration.ofMillis(2600));
            assertThat(names(delivered)).containsExactly("old", "rejoined-during-send");
        }
    }

    @Nested
    class AttachContinuation {

        @Test
        void cancelsImmediatelyWhenAttachedAfterLogout() {
            // Arrange
            NotificationSession session = coordinator.enqueue(
                    playerId, notification("first", NotificationPriority.NORMAL)).orElseThrow();
            coordinator.clearPlayerNotifications(playerId);
            TestTaskHandle continuation = new TestTaskHandle();

            // Act
            coordinator.attachContinuation(playerId, session, continuation);

            // Assert
            assertThat(continuation.cancelled).isTrue();
        }

        @Test
        void doesNotReplaceTheRejoinedSessionsHandleWhenAnOldOneIsAttached() {
            // Arrange
            NotificationSession oldSession = coordinator.enqueue(
                    playerId, notification("old", NotificationPriority.NORMAL)).orElseThrow();
            coordinator.clearPlayerNotifications(playerId);
            NotificationSession newSession = coordinator.enqueue(
                    playerId, notification("new", NotificationPriority.NORMAL)).orElseThrow();
            TestTaskHandle newContinuation = new TestTaskHandle();
            TestTaskHandle oldContinuation = new TestTaskHandle();

            // Act
            coordinator.attachContinuation(playerId, newSession, newContinuation);
            coordinator.attachContinuation(playerId, oldSession, oldContinuation);
            coordinator.clearPlayerNotifications(playerId);

            // Assert
            assertThat(oldContinuation.cancelled).isTrue();
            assertThat(newContinuation.cancelled).isTrue();
        }
    }

    @Nested
    class Stop {

        @Test
        void cancelsTheContinuationAndRejectsNewNotifications() {
            // Arrange
            NotificationSession session = coordinator.enqueue(
                    playerId, notification("first", NotificationPriority.NORMAL)).orElseThrow();
            TestTaskHandle continuation = new TestTaskHandle();
            coordinator.attachContinuation(playerId, session, continuation);

            // Act
            coordinator.stop();

            boolean cancelled = continuation.cancelled;
            Optional<NotificationSession> afterStop = coordinator.enqueue(
                    playerId, notification("after-stop", NotificationPriority.HIGH));
            Optional<Duration> afterStopDelivery = deliver(playerId, session);

            // Assert
            assertThat(cancelled).isTrue();
            assertThat(afterStop).isEmpty();
            assertThat(afterStopDelivery).isEmpty();
        }
    }

    private Optional<Duration> deliver(UUID recipientId, NotificationSession session) {
        inRecipientContext = true;
        try {
            return coordinator.deliverNext(recipientId, session);
        } finally {
            inRecipientContext = false;
        }
    }

    private Notification notification(String name, NotificationPriority priority) {
        return new Notification.ConfiguredTitle("test", "subject", name, priority);
    }

    private List<String> names(List<Notification> notifications) {
        return notifications.stream()
                .map(notification -> ((Notification.ConfiguredTitle) notification).displayName())
                .toList();
    }

    private static final class TestTaskHandle implements TaskHandle {
        private boolean cancelled;

        @Override
        public void cancel() {
            cancelled = true;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }
}
