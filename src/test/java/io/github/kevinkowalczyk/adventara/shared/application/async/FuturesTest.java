package io.github.kevinkowalczyk.adventara.shared.application.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FuturesTest {

    @Nested
    class AllOf {

        @Test
        void completesOnlyAfterEveryFuture() {
            // Arrange
            var first = new CompletableFuture<Void>();
            var second = new CompletableFuture<Void>();
            var all = Futures.allOf(List.of(first, second));

            // Act
            first.complete(null);

            // Assert
            assertThat(all).isNotDone();

            // Act
            second.complete(null);

            // Assert
            assertThat(all).isDone();
        }

        @Test
        void completesImmediatelyWhenEmpty() {
            // Act
            var all = Futures.allOf(List.of());

            // Assert
            assertThat(all).isDone();
        }

        @Test
        void failsWhenOneFutureFailed() {
            // Arrange
            var failed = CompletableFuture.<Void>failedFuture(new IllegalStateException("boom"));
            var ok = new CompletableFuture<Void>();
            var all = Futures.allOf(List.of(failed, ok));

            // Act
            ok.complete(null);

            // Assert
            assertThat(all).isCompletedExceptionally();
        }
    }

    @Nested
    class Call {

        @Test
        void returnsTheOperationsFuture() {
            // Arrange
            var future = new CompletableFuture<String>();

            // Act
            var result = Futures.call(() -> future);

            // Assert
            assertThat(result).isSameAs(future);
        }

        @Test
        void failsWhenTheOperationThrows() {
            // Act
            var result = Futures.call(() -> {
                throw new IllegalStateException("boom");
            });

            // Assert
            assertThat(result).isCompletedExceptionally();
        }

        @Test
        void doesNotSwallowErrors() {
            // Act & Assert
            assertThatThrownBy(() -> Futures.call(() -> {
                throw new AssertionError("fatal");
            })).isInstanceOf(AssertionError.class);
        }
    }
}
