package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerOperationQueueTest {

    private final PlayerOperationQueue queue = new PlayerOperationQueue();
    private final UUID player = UUID.randomUUID();

    @Nested
    class Enqueue {

        @Test
        void runsOperationsOfOnePlayerInSubmissionOrder() {
            // Arrange
            List<String> started = new ArrayList<>();
            CompletableFuture<String> first = new CompletableFuture<>();

            // Act
            var firstResult = queue.enqueue(player, () -> {
                started.add("first");
                return first;
            });
            var secondResult = queue.enqueue(player, () -> {
                started.add("second");
                return CompletableFuture.completedFuture("second");
            });

            // Assert
            assertThat(started).as("the second operation waits for the first").containsExactly("first");

            // Act
            first.complete("first");

            // Assert
            assertThat(firstResult.join()).isEqualTo("first");
            assertThat(secondResult.join()).isEqualTo("second");
            assertThat(started).containsExactly("first", "second");
        }

        @Test
        void startsTheNextOperationAfterTheFailureOfAPreviousAsyncOperation() {
            // Arrange
            List<String> started = new ArrayList<>();
            CompletableFuture<String> failing = new CompletableFuture<>();
            var failed = queue.enqueue(player, () -> {
                started.add("failing");
                return failing;
            });
            var next = queue.enqueue(player, () -> {
                started.add("next");
                return CompletableFuture.completedFuture("saved");
            });

            // Act
            failing.completeExceptionally(new IllegalStateException("database unavailable"));

            // Assert
            assertThat(failed).isCompletedExceptionally();
            assertThat(next.join()).isEqualTo("saved");
            assertThat(started).containsExactly("failing", "next");
        }

        @Test
        void completesTheFutureExceptionallyWhenTheOperationThrowsSynchronously() {
            // Arrange
            var thrower = queue.enqueue(player, () -> {
                throw new IllegalStateException("cannot start");
            });

            // Act
            var next = queue.enqueue(player, () -> CompletableFuture.completedFuture("after"));

            // Assert
            assertThat(thrower).isCompletedExceptionally();
            assertThatThrownBy(thrower::join).hasCauseInstanceOf(IllegalStateException.class);
            assertThat(next.join()).isEqualTo("after");
        }

        @Test
        void doesNotDelayOperationsOfOtherPlayers() {
            // Arrange
            UUID other = UUID.randomUUID();
            queue.enqueue(player, () -> new CompletableFuture<>());

            // Act
            var otherResult = queue.enqueue(other, () -> CompletableFuture.completedFuture("other"));

            // Assert
            assertThat(otherResult).isCompletedWithValue("other");
        }

        @Test
        void acceptsNewOperationsAfterTheQueueDrained() {
            // Arrange
            queue.enqueue(player, () -> CompletableFuture.completedFuture("done")).join();

            // Act
            var again = queue.enqueue(player, () -> CompletableFuture.completedFuture("again"));

            // Assert
            assertThat(again.join()).isEqualTo("again");
        }

        @Test
        void startsTheNextOperationAfterAPreviousResultWasCancelled() {
            // Arrange
            var first = queue.enqueue(player, () -> new CompletableFuture<String>());
            var next = queue.enqueue(player, () -> CompletableFuture.completedFuture("next"));

            // Act
            first.cancel(false);

            // Assert
            assertThat(next).isCompletedWithValue("next");
        }

        @Test
        void runsTheOperationOutsideTheQueueLock() {
            // Arrange
            List<Boolean> heldLock = new ArrayList<>();

            // Act
            queue.enqueue(player, () -> {
                heldLock.add(Thread.holdsLock(queue));
                return CompletableFuture.completedFuture(null);
            });

            // Assert
            assertThat(heldLock).containsExactly(false);
        }

        @Test
        void rejectsAMissingPlayer() {
            // Act & Assert
            assertThatThrownBy(() -> queue.enqueue(null, () -> CompletableFuture.completedFuture(null)))
                    .isInstanceOf(NullPointerException.class);
        }
    }
}
