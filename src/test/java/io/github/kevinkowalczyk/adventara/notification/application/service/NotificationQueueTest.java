package io.github.kevinkowalczyk.adventara.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import org.junit.jupiter.api.Test;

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
        assertThat(name(queue.poll())).isEqualTo("completed");
        assertThat(name(queue.poll())).isEqualTo("level-up");
        assertThat(name(queue.poll())).isEqualTo("unlocked");
        assertThat(name(queue.poll())).isEqualTo("activated");
        assertThat(name(queue.poll())).isEqualTo("progress");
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
        assertThat(name(queue.poll())).isEqualTo("completed");
        assertThat(name(queue.poll())).isEqualTo("unlocked");
        assertThat(name(queue.poll())).isEqualTo("old-progress");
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
        assertThat(name(queue.poll())).isEqualTo("first");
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
        assertThatThrownBy(() -> new NotificationQueue(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NotificationQueue(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private String name(Notification notification) {
        return ((Notification.ConfiguredTitle) notification).displayName();
    }

    private Notification notification(String name, NotificationPriority priority) {
        return new Notification.ConfiguredTitle("test", "subject", name, priority);
    }
}
