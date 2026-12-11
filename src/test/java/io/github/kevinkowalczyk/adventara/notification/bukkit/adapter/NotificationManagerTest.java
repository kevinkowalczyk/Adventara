package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.application.service.NotificationCoordinatorService;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Exercises player-context scheduling with a virtual scheduler and an output port test adapter. */
class NotificationManagerTest {

    private static final Duration NOTIFICATION_INTERVAL = Duration.ofMillis(2600);

    private final UUID playerId = UUID.randomUUID();
    private final QueuedPlayerScheduler scheduler = new QueuedPlayerScheduler();
    private final List<Notification> delivered = new ArrayList<>();
    private NotificationManager manager;
    private boolean recipientAvailable = true;
    private boolean failDelivery;

    @BeforeEach
    void setUp() {
        NotificationCoordinatorService coordinator = new NotificationCoordinatorService(
                (recipient, notification) -> {
                    assertThat(scheduler.inPlayerContext)
                            .as("delivery must run in the player context").isTrue();
                    if (failDelivery) {
                        throw new IllegalStateException("delivery failed");
                    }
                    if (!recipientAvailable) {
                        return NotificationDeliveryResult.UNAVAILABLE;
                    }
                    delivered.add(notification);
                    return NotificationDeliveryResult.DELIVERED;
                });
        manager = new NotificationManager(scheduler, coordinator);
    }

    @Nested
    class Enqueue {

        @Test
        void collectsTheEventBurstBeforeShowingTheHighestPriorityNotification() {
            // Arrange
            Notification unlocked = notification("unlocked", NotificationPriority.NORMAL);
            Notification completed = notification("completed", NotificationPriority.HIGH);
            Notification progress = notification("progress", NotificationPriority.LOW);

            // Act
            manager.enqueue(playerId, unlocked);
            manager.enqueue(playerId, completed);
            manager.enqueue(playerId, progress);

            // Assert
            assertThat(delivered).isEmpty();
            assertThat(scheduler.playerTasks).hasSize(1);

            // Act
            scheduler.runPlayerTasks();
            advanceAndDeliver(NOTIFICATION_INTERVAL);
            advanceAndDeliver(NOTIFICATION_INTERVAL);

            // Assert
            assertThat(names(delivered)).containsExactly("completed", "unlocked", "progress");
        }

        @Test
        void continuesTheExistingSequenceWhenEnqueuedDuringTheFinalPause() {
            // Arrange
            manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();

            // Act
            manager.enqueue(playerId, notification("second", NotificationPriority.NORMAL));
            advanceAndDeliver(NOTIFICATION_INTERVAL.minusMillis(1));

            // Assert
            assertThat(names(delivered)).containsExactly("first");

            // Act
            advanceAndDeliver(Duration.ofMillis(1));

            // Assert
            assertThat(names(delivered)).containsExactly("first", "second");
        }

        @Test
        void admitsAnAchievementByReplacingProgressWhenTheQueueIsFull() {
            // Arrange
            for (int index = 0; index < 12; index++) {
                manager.enqueue(playerId, notification("progress-" + index, NotificationPriority.LOW));
            }
            Notification achievement = notification("completed", NotificationPriority.HIGH);

            // Act
            manager.enqueue(playerId, achievement);
            scheduler.runPlayerTasks();
            for (int index = 0; index < 12; index++) {
                advanceAndDeliver(NOTIFICATION_INTERVAL);
            }

            // Assert
            assertThat(names(delivered)).hasSize(12).first().isEqualTo("completed");
            assertThat(names(delivered)).doesNotContain("progress-11");
        }

        @Test
        void concurrentSubmissionsStartOnlyOneBoundedSequence() throws Exception {
            // Arrange
            Runnable[] producers = new Runnable[4];
            for (int worker = 0; worker < producers.length; worker++) {
                int producer = worker;
                producers[worker] = () -> {
                    for (int index = 0; index < 8; index++) {
                        manager.enqueue(playerId,
                                notification(producer + "-" + index, NotificationPriority.NORMAL));
                    }
                };
            }

            // Act
            ConcurrentTestActions.runConcurrently(producers);

            // Assert
            assertThat(scheduler.playerTasks).hasSize(1);

            // Act
            scheduler.runPlayerTasks();
            for (int index = 0; index < 12; index++) {
                advanceAndDeliver(NOTIFICATION_INTERVAL);
            }

            // Assert
            assertThat(delivered).hasSize(12).doesNotHaveDuplicates();
        }
    }

    @Nested
    class Titles {

        @Test
        void finishItsEntireDurationBeforeTheNextMessage() {
            // Arrange
            Notification title = notification("title", NotificationPriority.NORMAL);
            Notification achievement = notification("achievement", NotificationPriority.HIGH);
            manager.enqueue(playerId, title);
            scheduler.runPlayerTasks();

            // Act
            manager.enqueue(playerId, achievement);
            advanceAndDeliver(NOTIFICATION_INTERVAL.minusMillis(1));

            // Assert
            assertThat(names(delivered)).containsExactly("title");

            // Act
            advanceAndDeliver(Duration.ofMillis(1));

            // Assert
            assertThat(names(delivered)).containsExactly("title", "achievement");
        }

        @Test
        void keepsTheDurationAndContinuesWithTheNextMessageAfterADeliveryFailure() {
            // Arrange
            manager.enqueue(playerId, notification("failed-title", NotificationPriority.HIGH));
            Notification next = notification("next", NotificationPriority.NORMAL);
            manager.enqueue(playerId, next);
            failDelivery = true;
            scheduler.runPlayerTasks();

            // Act
            failDelivery = false;
            advanceAndDeliver(NOTIFICATION_INTERVAL.minusMillis(1));

            // Assert
            assertThat(delivered).isEmpty();

            // Act
            advanceAndDeliver(Duration.ofMillis(1));

            // Assert
            assertThat(names(delivered)).containsExactly("next");
        }
    }

    @Nested
    class Clear {

        @Test
        void cancelsTheContinuationAndDiscardsAnAlreadyQueuedPlayerCallback() {
            // Arrange
            manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL));
            manager.enqueue(playerId, notification("old", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();
            scheduler.advanceTimeBy(NOTIFICATION_INTERVAL);
            Runnable oldCallback = scheduler.playerTasks.getFirst();

            // Act
            manager.clearPlayerNotifications(playerId);
            manager.enqueue(playerId, notification("new", NotificationPriority.NORMAL));
            oldCallback.run();
            scheduler.runPlayerTasks();

            // Assert
            assertThat(names(delivered)).containsExactly("first", "new");
        }

        @Test
        void cancelsWaitingTimersAndPreservesAnotherPlayersSequence() {
            // Arrange
            UUID otherPlayer = UUID.randomUUID();
            manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL));
            manager.enqueue(playerId, notification("discarded", NotificationPriority.NORMAL));
            manager.enqueue(otherPlayer, notification("other-first", NotificationPriority.NORMAL));
            manager.enqueue(otherPlayer, notification("other-second", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();

            // Act
            manager.clearPlayerNotifications(playerId);
            advanceAndDeliver(NOTIFICATION_INTERVAL);

            // Assert
            assertThat(scheduler.handles.getFirst().isCancelled()).isTrue();
            assertThat(names(delivered)).containsExactly("first", "other-first", "other-second");
        }
    }

    @Nested
    class Destroy {

        @Test
        void cancelsTimersIgnoresQueuedCallbacksAndRejectsNewSubmissions() {
            // Arrange
            manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();
            manager.enqueue(UUID.randomUUID(), notification("queued", NotificationPriority.NORMAL));

            // Act
            manager.destroy();
            scheduler.runPlayerTasks();
            manager.enqueue(playerId, notification("after-shutdown", NotificationPriority.HIGH));
            advanceAndDeliver(Duration.ofSeconds(10));

            // Assert
            assertThat(scheduler.handles.getFirst().isCancelled()).isTrue();
            assertThat(names(delivered)).containsExactly("first");
            assertThat(scheduler.playerTasks).isEmpty();
        }
    }

    @Nested
    class Recovery {

        @Test
        void discardsTheOldSequenceAndAcceptsANewOneAfterRejoin() {
            // Arrange
            scheduler.playerAvailable = false;
            manager.enqueue(playerId, notification("offline", NotificationPriority.NORMAL));

            // Act
            scheduler.playerAvailable = true;
            manager.enqueue(playerId, notification("online", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();

            // Assert
            assertThat(names(delivered)).containsExactly("online");
        }

        @Test
        void discardsTheQueueWhenTheRecipientIsMissingAtDelivery() {
            // Arrange
            manager.enqueue(playerId, notification("missing", NotificationPriority.NORMAL));
            recipientAvailable = false;
            scheduler.runPlayerTasks();

            // Act
            recipientAvailable = true;
            manager.enqueue(playerId, notification("new", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();

            // Assert
            assertThat(names(delivered)).containsExactly("new");
        }

        @Test
        void doesNotLeaveAStuckSequenceAfterASchedulingFailure() {
            // Arrange
            scheduler.rejectAsync = true;
            manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL));
            scheduler.runPlayerTasks();

            // Act
            scheduler.rejectAsync = false;
            Notification next = notification("next", NotificationPriority.NORMAL);
            manager.enqueue(playerId, next);
            scheduler.runPlayerTasks();

            // Assert
            assertThat(names(delivered)).containsExactly("first", "next");
        }
    }

    private void advanceAndDeliver(Duration elapsed) {
        scheduler.advanceTimeBy(elapsed);
        scheduler.runPlayerTasks();
    }

    private Notification notification(String name, NotificationPriority priority) {
        return new Notification.ConfiguredTitle("test", "subject", name, priority);
    }

    private List<String> names(List<Notification> notifications) {
        return notifications.stream()
                .map(notification -> ((Notification.ConfiguredTitle) notification).displayName())
                .toList();
    }

    private static final class QueuedPlayerScheduler extends TestPlatformTaskScheduler {
        private final List<Runnable> playerTasks = new ArrayList<>();
        private final List<TaskHandle> handles = new ArrayList<>();
        private boolean playerAvailable = true;
        private boolean inPlayerContext;
        private boolean rejectAsync;

        @Override
        public boolean executeForPlayer(UUID playerId, Runnable task) {
            if (!playerAvailable) {
                return false;
            }
            playerTasks.add(task);
            return true;
        }

        @Override
        public TaskHandle scheduleAsync(Duration delay, Runnable task) {
            if (rejectAsync) {
                throw new RejectedExecutionException("scheduler stopped");
            }
            TaskHandle handle = super.scheduleAsync(delay, task);
            handles.add(handle);
            return handle;
        }

        private void runPlayerTasks() {
            List<Runnable> due = List.copyOf(playerTasks);
            playerTasks.clear();
            inPlayerContext = true;
            try {
                due.forEach(Runnable::run);
            } finally {
                inPlayerContext = false;
            }
        }
    }
}
