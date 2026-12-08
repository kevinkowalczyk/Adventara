package io.github.kevinkowalczyk.adventara.shared.application.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class FuturesTest {

    @Test
    void allOf_ShouldCompleteOnlyAfterEveryFuture() {
        var first = new CompletableFuture<Void>();
        var second = new CompletableFuture<Void>();
        var all = Futures.allOf(List.of(first, second));

        first.complete(null);
        assertThat(all).isNotDone();

        second.complete(null);
        assertThat(all).isDone();
    }

    @Test
    void allOf_ShouldCompleteImmediately_WhenEmpty() {
        assertThat(Futures.allOf(List.of())).isDone();
    }

    @Test
    void allOf_ShouldFail_WhenOneFutureFailed() {
        var failed = CompletableFuture.<Void>failedFuture(new IllegalStateException("boom"));
        var ok = new CompletableFuture<Void>();
        var all = Futures.allOf(List.of(failed, ok));

        ok.complete(null);

        assertThat(all).isCompletedExceptionally();
    }

    @Test
    void call_ShouldReturnTheOperationsFuture() {
        var future = new CompletableFuture<String>();

        assertThat(Futures.call(() -> future)).isSameAs(future);
    }

    @Test
    void call_ShouldFail_WhenTheOperationThrows() {
        var result = Futures.call(() -> {
            throw new IllegalStateException("boom");
        });

        assertThat(result).isCompletedExceptionally();
    }

    @Test
    void call_ShouldNotSwallowErrors() {
        assertThatThrownBy(() -> Futures.call(() -> {
            throw new AssertionError("fatal");
        })).isInstanceOf(AssertionError.class);
    }
}
