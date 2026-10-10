package de.htwsaar.stl.adventara.notification.bukkit;

import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;

import static org.assertj.core.api.Assertions.assertThat;

/** Exercises delivery and disconnect races with virtual time and a sender boundary, without Bukkit mocks. */
class NotificationManagerTest {

    private final UUID playerId = UUID.randomUUID();
    private final QueuedPlayerScheduler scheduler = new QueuedPlayerScheduler();
    private final List<Notification> delivered = new ArrayList<>();
    private NotificationManager manager;
    private boolean recipientAvailable = true;
    private boolean failDelivery;

    @BeforeEach
    void setUp() {
        manager = new NotificationManager(scheduler, (recipient, notification) -> {
            assertThat(scheduler.inPlayerContext).as("delivery must run in the player context").isTrue();
            if (failDelivery) {
                throw new IllegalStateException("delivery failed");
            }
            if (!recipientAvailable) {
                return false;
            }
            delivered.add(notification);
            return true;
        });
    }

    @Test
    void eventBurst_ShouldBeCollectedBeforeShowingTheHighestPriorityNotification() {
        // Arrange
        Notification unlocked = notification("unlocked", NotificationPriority.NORMAL, Duration.ZERO);
        Notification completed = notification("completed", NotificationPriority.HIGH, Duration.ZERO);
        Notification progress = notification("progress", NotificationPriority.LOW, Duration.ZERO);

        // Act
        manager.enqueue(playerId, unlocked);
        manager.enqueue(playerId, completed);
        manager.enqueue(playerId, progress);

        // Assert
        assertThat(delivered).isEmpty();
        assertThat(scheduler.playerTasks).hasSize(1);
        scheduler.runPlayerTasks();
        advanceAndDeliver(Duration.ofMillis(200));
        advanceAndDeliver(Duration.ofMillis(200));
        assertThat(delivered).containsExactly(completed, unlocked, progress);
    }

    @Test
    void activeTitle_ShouldFinishItsEntireDurationBeforeTheNextMessage() {
        // Arrange
        Notification title = notification("title", NotificationPriority.NORMAL, Duration.ofMillis(2400));
        Notification achievement = notification("achievement", NotificationPriority.HIGH, Duration.ZERO);
        manager.enqueue(playerId, title);
        scheduler.runPlayerTasks();

        // Act
        manager.enqueue(playerId, achievement);
        advanceAndDeliver(Duration.ofMillis(2599));

        // Assert
        assertThat(delivered).containsExactly(title);
        advanceAndDeliver(Duration.ofMillis(1));
        assertThat(delivered).containsExactly(title, achievement);
    }

    @Test
    void enqueue_DuringTheFinalPause_ShouldContinueTheExistingSequence() {
        // Arrange
        Notification first = notification("first", NotificationPriority.NORMAL, Duration.ZERO);
        Notification second = notification("second", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, first);
        scheduler.runPlayerTasks();

        // Act
        manager.enqueue(playerId, second);
        advanceAndDeliver(Duration.ofMillis(199));

        // Assert
        assertThat(delivered).containsExactly(first);
        advanceAndDeliver(Duration.ofMillis(1));
        assertThat(delivered).containsExactly(first, second);
    }

    @Test
    void clear_ShouldCancelTheContinuationAndDiscardAnAlreadyQueuedPlayerCallback() {
        // Arrange
        manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL, Duration.ZERO));
        manager.enqueue(playerId, notification("old", NotificationPriority.NORMAL, Duration.ZERO));
        scheduler.runPlayerTasks();
        scheduler.advanceTimeBy(Duration.ofMillis(200));
        Runnable oldCallback = scheduler.playerTasks.getFirst();

        // Act
        manager.clearPlayerNotifications(playerId);
        Notification rejoined = notification("new", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, rejoined);
        oldCallback.run();
        scheduler.runPlayerTasks();

        // Assert
        assertThat(delivered).extracting(notification -> ((TestNotification) notification).name())
                .containsExactly("first", "new");
    }

    @Test
    void clear_ShouldCancelWaitingTimersAndPreserveAnotherPlayersSequence() {
        // Arrange
        UUID otherPlayer = UUID.randomUUID();
        manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL, Duration.ZERO));
        manager.enqueue(playerId, notification("discarded", NotificationPriority.NORMAL, Duration.ZERO));
        manager.enqueue(otherPlayer, notification("other-first", NotificationPriority.NORMAL, Duration.ZERO));
        manager.enqueue(otherPlayer, notification("other-second", NotificationPriority.NORMAL, Duration.ZERO));
        scheduler.runPlayerTasks();

        // Act
        manager.clearPlayerNotifications(playerId);
        advanceAndDeliver(Duration.ofMillis(200));

        // Assert
        assertThat(scheduler.handles.getFirst().isCancelled()).isTrue();
        assertThat(delivered).extracting(notification -> ((TestNotification) notification).name())
                .containsExactly("first", "other-first", "other-second");
    }

    @Test
    void destroy_ShouldCancelTimersIgnoreQueuedCallbacksAndRejectNewSubmissions() {
        // Arrange
        manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL, Duration.ZERO));
        scheduler.runPlayerTasks();
        manager.enqueue(UUID.randomUUID(), notification("queued", NotificationPriority.NORMAL, Duration.ZERO));

        // Act
        manager.destroy();
        scheduler.runPlayerTasks();
        manager.enqueue(playerId, notification("after-shutdown", NotificationPriority.HIGH, Duration.ZERO));
        advanceAndDeliver(Duration.ofSeconds(10));

        // Assert
        assertThat(scheduler.handles.getFirst().isCancelled()).isTrue();
        assertThat(delivered).hasSize(1);
        assertThat(scheduler.playerTasks).isEmpty();
    }

    @Test
    void offlinePlayer_ShouldDiscardTheOldSequenceAndAcceptANewOneAfterRejoin() {
        // Arrange
        scheduler.playerAvailable = false;
        manager.enqueue(playerId, notification("offline", NotificationPriority.NORMAL, Duration.ZERO));

        // Act
        scheduler.playerAvailable = true;
        Notification next = notification("online", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, next);
        scheduler.runPlayerTasks();

        // Assert
        assertThat(delivered).containsExactly(next);
    }

    @Test
    void recipientMissingAtDelivery_ShouldDiscardTheQueue() {
        // Arrange
        manager.enqueue(playerId, notification("missing", NotificationPriority.NORMAL, Duration.ZERO));
        recipientAvailable = false;
        scheduler.runPlayerTasks();

        // Act
        recipientAvailable = true;
        Notification next = notification("new", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, next);
        scheduler.runPlayerTasks();

        // Assert
        assertThat(delivered).containsExactly(next);
    }

    @Test
    void deliveryFailure_ShouldKeepTheDurationAndContinueWithTheNextMessage() {
        // Arrange
        manager.enqueue(playerId, notification("failed-title", NotificationPriority.HIGH, Duration.ofSeconds(1)));
        Notification next = notification("next", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, next);
        failDelivery = true;
        scheduler.runPlayerTasks();

        // Act
        failDelivery = false;
        advanceAndDeliver(Duration.ofMillis(1199));

        // Assert
        assertThat(delivered).isEmpty();
        advanceAndDeliver(Duration.ofMillis(1));
        assertThat(delivered).containsExactly(next);
    }

    @Test
    void schedulingFailure_ShouldNotLeaveAStuckSequence() {
        // Arrange
        scheduler.rejectAsync = true;
        manager.enqueue(playerId, notification("first", NotificationPriority.NORMAL, Duration.ZERO));
        scheduler.runPlayerTasks();

        // Act
        scheduler.rejectAsync = false;
        Notification next = notification("next", NotificationPriority.NORMAL, Duration.ZERO);
        manager.enqueue(playerId, next);
        scheduler.runPlayerTasks();

        // Assert
        assertThat(delivered).hasSize(2).last().isSameAs(next);
    }

    @Test
    void fullQueue_ShouldAdmitAnAchievementByReplacingProgress() {
        // Arrange
        for (int index = 0; index < 12; index++) {
            manager.enqueue(playerId, notification("progress-" + index, NotificationPriority.LOW, Duration.ZERO));
        }
        Notification achievement = notification("completed", NotificationPriority.HIGH, Duration.ZERO);

        // Act
        manager.enqueue(playerId, achievement);
        scheduler.runPlayerTasks();
        for (int index = 0; index < 12; index++) {
            advanceAndDeliver(Duration.ofMillis(200));
        }

        // Assert
        assertThat(delivered).hasSize(12).first().isSameAs(achievement);
        assertThat(delivered).extracting(notification -> ((TestNotification) notification).name())
                .doesNotContain("progress-11");
    }

    @Test
    void concurrentSubmissions_ShouldStartOnlyOneBoundedSequence() throws Exception {
        // Arrange
        Runnable[] producers = new Runnable[4];
        for (int worker = 0; worker < producers.length; worker++) {
            int producer = worker;
            producers[worker] = () -> {
                for (int index = 0; index < 8; index++) {
                    manager.enqueue(playerId, notification(producer + "-" + index,
                            NotificationPriority.NORMAL, Duration.ZERO));
                }
            };
        }

        // Act
        ConcurrentTestActions.runConcurrently(producers);

        // Assert
        assertThat(scheduler.playerTasks).hasSize(1);
        scheduler.runPlayerTasks();
        for (int index = 0; index < 12; index++) {
            advanceAndDeliver(Duration.ofMillis(200));
        }
        assertThat(delivered).hasSize(12).doesNotHaveDuplicates();
    }

    private void advanceAndDeliver(Duration elapsed) {
        scheduler.advanceTimeBy(elapsed);
        scheduler.runPlayerTasks();
    }

    private Notification notification(String name, NotificationPriority priority, Duration duration) {
        return new TestNotification(name, priority, duration);
    }

    private record TestNotification(String name, NotificationPriority priority, Duration displayDuration)
            implements Notification {
        @Override
        public void send(Player player) {
            throw new AssertionError("Tests must use the sender boundary instead of Bukkit");
        }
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
