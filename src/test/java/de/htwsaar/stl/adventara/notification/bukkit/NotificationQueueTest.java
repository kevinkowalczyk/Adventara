package de.htwsaar.stl.adventara.notification.bukkit;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationQueueTest {

    @Test
    void poll_ShouldPrioritizeAchievementsAndPreserveArrivalOrderWithinPriorities() {
        // Arrange
        NotificationQueue queue = new NotificationQueue(6);
        Notification progress = notification("progress", NotificationPriority.LOW);
        Notification unlocked = notification("unlocked", NotificationPriority.NORMAL);
        Notification completed = notification("completed", NotificationPriority.HIGH);
        Notification levelUp = notification("level-up", NotificationPriority.HIGH);
        Notification activated = notification("activated", NotificationPriority.NORMAL);
        queue.add(progress);
        queue.add(unlocked);
        queue.add(completed);
        queue.add(levelUp);
        queue.add(activated);

        // Act / Assert
        assertThat(queue.poll()).isSameAs(completed);
        assertThat(queue.poll()).isSameAs(levelUp);
        assertThat(queue.poll()).isSameAs(unlocked);
        assertThat(queue.poll()).isSameAs(activated);
        assertThat(queue.poll()).isSameAs(progress);
        assertThat(queue.poll()).isNull();
    }

    @Test
    void add_WhenFull_ShouldReplaceTheNewestLowestPriorityMessage() {
        // Arrange
        NotificationQueue queue = new NotificationQueue(3);
        Notification oldestProgress = notification("old-progress", NotificationPriority.LOW);
        Notification newestProgress = notification("new-progress", NotificationPriority.LOW);
        Notification unlocked = notification("unlocked", NotificationPriority.NORMAL);
        Notification completed = notification("completed", NotificationPriority.HIGH);
        queue.add(oldestProgress);
        queue.add(newestProgress);
        queue.add(unlocked);

        // Act / Assert
        assertThat(queue.add(completed)).isTrue();
        assertThat(queue.size()).isEqualTo(3);
        assertThat(queue.poll()).isSameAs(completed);
        assertThat(queue.poll()).isSameAs(unlocked);
        assertThat(queue.poll()).isSameAs(oldestProgress);
    }

    @Test
    void add_WhenFull_ShouldKeepEarlierMessagesOfTheSamePriority() {
        // Arrange
        NotificationQueue queue = new NotificationQueue(1);
        Notification first = notification("first", NotificationPriority.HIGH);
        queue.add(first);

        // Act / Assert
        assertThat(queue.add(notification("second", NotificationPriority.HIGH))).isFalse();
        assertThat(queue.add(notification("progress", NotificationPriority.LOW))).isFalse();
        assertThat(queue.poll()).isSameAs(first);
        assertThat(queue.poll()).isNull();
    }

    @Test
    void clear_ShouldDiscardPendingMessagesAndAllowReuse() {
        // Arrange
        NotificationQueue queue = new NotificationQueue(1);
        queue.add(notification("old", NotificationPriority.HIGH));

        // Act
        queue.clear();
        Notification next = notification("new", NotificationPriority.NORMAL);

        // Assert
        assertThat(queue.size()).isZero();
        assertThat(queue.add(next)).isTrue();
        assertThat(queue.poll()).isSameAs(next);
    }

    @Test
    void constructor_ShouldRejectNonPositiveCapacity() {
        assertThatThrownBy(() -> new NotificationQueue(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationQueue(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    private Notification notification(String name, NotificationPriority priority) {
        return new TestNotification(name, priority);
    }

    private record TestNotification(String name, NotificationPriority priority) implements Notification {
        @Override
        public void send(Player player) {
            throw new AssertionError("Queue tests must not access Bukkit");
        }

        @Override
        public Duration displayDuration() {
            return Duration.ZERO;
        }
    }
}
