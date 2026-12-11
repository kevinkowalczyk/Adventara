package io.github.kevinkowalczyk.adventara.notification.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class NotificationQueueTest {

    @Nested
    class Poll {

        @Test
        void prioritizesAchievementsAndPreservesArrivalOrderWithinPriorities() {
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

            // Act
            List<String> polled = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                polled.add(name(queue.poll()));
            }
            Notification afterDrain = queue.poll();

            // Assert
            assertThat(polled).containsExactly("completed", "level-up", "unlocked", "activated", "progress");
            assertThat(afterDrain).isNull();
        }
    }

    @Nested
    class Add {

        @Test
        void replacesTheNewestLowestPriorityMessageWhenFull() {
            // Arrange
            NotificationQueue queue = new NotificationQueue(3);
            Notification oldestProgress = notification("old-progress", NotificationPriority.LOW);
            Notification newestProgress = notification("new-progress", NotificationPriority.LOW);
            Notification unlocked = notification("unlocked", NotificationPriority.NORMAL);
            Notification completed = notification("completed", NotificationPriority.HIGH);
            queue.add(oldestProgress);
            queue.add(newestProgress);
            queue.add(unlocked);

            // Act
            boolean added = queue.add(completed);
            int size = queue.size();
            List<String> polled = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                polled.add(name(queue.poll()));
            }

            // Assert
            assertThat(added).isTrue();
            assertThat(size).isEqualTo(3);
            assertThat(polled).containsExactly("completed", "unlocked", "old-progress");
        }

        @Test
        void keepsEarlierMessagesOfTheSamePriorityWhenFull() {
            // Arrange
            NotificationQueue queue = new NotificationQueue(1);
            Notification first = notification("first", NotificationPriority.HIGH);
            queue.add(first);

            // Act
            boolean addedSamePriority = queue.add(notification("second", NotificationPriority.HIGH));
            boolean addedLowerPriority = queue.add(notification("progress", NotificationPriority.LOW));
            String polled = name(queue.poll());
            Notification afterDrain = queue.poll();

            // Assert
            assertThat(addedSamePriority).isFalse();
            assertThat(addedLowerPriority).isFalse();
            assertThat(polled).isEqualTo("first");
            assertThat(afterDrain).isNull();
        }
    }

    @Nested
    class Clear {

        @Test
        void discardsPendingMessagesAndAllowsReuse() {
            // Arrange
            NotificationQueue queue = new NotificationQueue(1);
            queue.add(notification("old", NotificationPriority.HIGH));

            // Act
            queue.clear();
            Notification next = notification("new", NotificationPriority.NORMAL);
            int sizeAfterClear = queue.size();
            boolean added = queue.add(next);

            // Assert
            assertThat(sizeAfterClear).isZero();
            assertThat(added).isTrue();
            assertThat(queue.poll()).isSameAs(next);
        }
    }

    @Nested
    class Constructor {

        @Test
        void rejectsNonPositiveCapacity() {
            // Act & Assert
            assertThatThrownBy(() -> new NotificationQueue(0))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new NotificationQueue(-1))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    private String name(Notification notification) {
        return ((Notification.ConfiguredTitle) notification).displayName();
    }

    private Notification notification(String name, NotificationPriority priority) {
        return new Notification.ConfiguredTitle("test", "subject", name, priority);
    }
}
