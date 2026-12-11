package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DatabaseWorker")
class DatabaseWorkerTest {

    private final DatabaseWorker worker = new DatabaseWorker();

    @AfterEach
    void close() {
        worker.close();
    }

    /** Work that does not finish before the test says so. */
    private CompletableFuture<Void> block(CountDownLatch release) {
        CountDownLatch started = new CountDownLatch(1);
        CompletableFuture<Void> blocked = worker.submit(() -> {
            started.countDown();
            await(release);
            return null;
        });
        await(started);
        return blocked;
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).as("waited too long").isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    @Nested
    class Submit {

        @Test
        @DisplayName("runs the work in the order it was submitted, on one thread of its own")
        void runsInOrderOnOneThread() {
            // Arrange
            List<String> calls = new CopyOnWriteArrayList<>();
            CountDownLatch release = new CountDownLatch(1);
            block(release);

            // Act: all of it is queued while the first piece is still busy
            CompletableFuture<Void> last = null;
            for (int i = 0; i < 20; i++) {
                int number = i;
                last = worker.submit(() -> {
                    calls.add(number + " " + Thread.currentThread().getName());
                    return null;
                });
            }
            release.countDown();
            last.orTimeout(10, TimeUnit.SECONDS).join();

            // Assert
            assertThat(calls).hasSize(20).allSatisfy(call -> assertThat(call).endsWith(" Adventara-Database"));
            assertThat(calls).extracting(call -> Integer.parseInt(call.split(" ")[0]))
                    .containsExactlyElementsOf(java.util.stream.IntStream.range(0, 20).boxed().toList());
        }

        @Test
        @DisplayName("gives the result of the work")
        void givesTheResultOfTheWork() {
            // Act
            String result = worker.submit(() -> "done").orTimeout(10, TimeUnit.SECONDS).join();

            // Assert
            assertThat(result).isEqualTo("done");
        }

        @Test
        @DisplayName("goes on with the next work after one fails, and tells the one that failed")
        void goesOnWithTheNextWorkWhenWorkFails() {
            // Arrange
            CountDownLatch release = new CountDownLatch(1);
            block(release);
            CompletableFuture<Object> failing = worker.submit(() -> {
                throw new IllegalStateException("disk is full");
            });
            CompletableFuture<String> next = worker.submit(() -> "next");

            // Act
            release.countDown();

            // Assert
            assertThat(next.orTimeout(10, TimeUnit.SECONDS).join()).isEqualTo("next");
            assertThatThrownBy(() -> failing.orTimeout(10, TimeUnit.SECONDS).join()).isInstanceOf(CompletionException.class)
                    .hasCauseInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("never runs work that was cancelled before its turn, and goes on with the rest")
        void skipsWorkCancelledBeforeItsTurn() {
            // Arrange
            AtomicBoolean ran = new AtomicBoolean();
            CountDownLatch release = new CountDownLatch(1);
            block(release);
            CompletableFuture<Object> cancelled = worker.submit(() -> {
                ran.set(true);
                return null;
            });
            CompletableFuture<String> next = worker.submit(() -> "next");

            // Act
            cancelled.cancel(false);
            release.countDown();

            // Assert
            assertThat(next.orTimeout(10, TimeUnit.SECONDS).join()).isEqualTo("next");
            assertThat(ran).isFalse();
            assertThat(cancelled).isCancelled();
        }

        @Test
        void rejectsNullWork() {
            // Act & Assert
            assertThatNullPointerException().isThrownBy(() -> worker.submit(null));
        }
    }

    @Nested
    class Close {

        @Test
        @DisplayName("waits for everything it has accepted when it is closed")
        void waitsForAcceptedWork() throws InterruptedException {
            // Arrange
            AtomicBoolean written = new AtomicBoolean();
            CountDownLatch release = new CountDownLatch(1);
            block(release);
            worker.submit(() -> {
                written.set(true);
                return null;
            });
            Thread closing = new Thread(worker::close);

            // Act
            closing.start();
            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
            while (closing.getState() != Thread.State.TIMED_WAITING) {
                assertThat(System.nanoTime()).as("close() never started to wait").isLessThan(deadline);
                assertThat(closing.isAlive()).as("close() returned although work is queued").isTrue();
                Thread.onSpinWait();
            }
            assertThat(written).as("Nothing ran while it was blocked").isFalse();
            release.countDown();
            closing.join(10_000);

            // Assert
            assertThat(closing.isAlive()).isFalse();
            assertThat(written).as("close() returned after the queued work was done").isTrue();
        }

        @Test
        @DisplayName("fails the work that is stuck and the work that is dropped when closing takes too long")
        void failsFuturesWhenClosingTakesTooLong() {
            // Arrange
            DatabaseWorker impatient = new DatabaseWorker(Duration.ofMillis(50));
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch never = new CountDownLatch(1);
            AtomicBoolean ran = new AtomicBoolean();
            CompletableFuture<Object> stuck = impatient.submit(() -> {
                started.countDown();
                awaitUninterruptibly(never); // like a disk that does not answer
                return null;
            });
            await(started);
            CompletableFuture<Object> first = impatient.submit(() -> {
                ran.set(true);
                return null;
            });
            CompletableFuture<String> second = impatient.submit(() -> "second");

            // Act
            try {
                impatient.close();

                // Assert
                assertThat(List.of(stuck, first, second)).allSatisfy(
                        future -> assertThat(future).as("Whoever waits learns that it is lost").isCompletedExceptionally());
                assertThatThrownBy(first::join).hasMessageContaining("before this was written");
                assertThatThrownBy(stuck::join).hasMessageContaining("may not be written");
            } finally {
                never.countDown();
            }
            assertThat(ran).as("Dropped work never runs").isFalse();
        }

        @Test
        @DisplayName("fails work the thread has taken but not begun when the time is over, and never begins it")
        void givesUpWorkBetweenQueueAndStart() {
            // Arrange: the thread took the work out of the queue, and is not allowed to go on before the close
            HeldThread held = new HeldThread();
            DatabaseWorker impatient = new DatabaseWorker(Duration.ZERO, held);
            AtomicBoolean ran = new AtomicBoolean();
            CompletableFuture<Object> taken = impatient.submit(() -> {
                ran.set(true);
                return null;
            });

            // Act
            impatient.close();

            // Assert
            assertThat(taken).as("Whoever waits learns that it is lost").isCompletedExceptionally();
            assertThatThrownBy(() -> taken.getNow(null)).hasMessageContaining("before this was written");
            held.taken.getFirst().run();
            assertThat(ran).as("It was said to be lost, so it must not be written after all").isFalse();
        }

        @Test
        @DisplayName("never begins work that was cancelled after the thread had taken it")
        void neverBeginsWorkCancelledAfterTaken() {
            // Arrange
            HeldThread held = new HeldThread();
            DatabaseWorker slow = new DatabaseWorker(Duration.ZERO, held);
            AtomicBoolean ran = new AtomicBoolean();
            CompletableFuture<Object> taken = slow.submit(() -> {
                ran.set(true);
                return null;
            });

            // Act
            taken.cancel(false);
            held.taken.getFirst().run();

            // Assert
            assertThat(ran).isFalse();
        }

        @Test
        @DisplayName("does everything it has accepted when the closing thread is interrupted, and keeps the interrupt")
        void writesEverythingWhenInterruptedWhileClosing() throws InterruptedException {
            // Arrange
            AtomicBoolean written = new AtomicBoolean();
            AtomicBoolean stillInterrupted = new AtomicBoolean();
            CountDownLatch release = new CountDownLatch(1);
            block(release);
            CompletableFuture<Object> last = worker.submit(() -> {
                written.set(true);
                return null;
            });
            Thread closing = new Thread(() -> {
                Thread.currentThread().interrupt();
                worker.close();
                stillInterrupted.set(Thread.currentThread().isInterrupted());
            });

            // Act
            closing.start();
            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
            while (closing.getState() != Thread.State.TIMED_WAITING) {
                assertThat(System.nanoTime()).as("close() never started to wait").isLessThan(deadline);
                assertThat(closing.isAlive()).as("close() gave up because of the interrupt").isTrue();
                Thread.onSpinWait();
            }
            release.countDown();
            closing.join(10_000);

            // Assert
            assertThat(closing.isAlive()).isFalse();
            assertThat(written).isTrue();
            assertThat(last).isCompleted();
            assertThat(stillInterrupted).isTrue();
        }

        @Test
        @DisplayName("can be closed twice")
        void acceptsASecondClose() {
            // Act & Assert
            worker.close();
            worker.close();
        }
    }

    @Nested
    class SubmitAfterClose {

        @Test
        @DisplayName("fails in the future, and does not throw, after it was closed")
        void failsInTheFuture() {
            // Arrange
            worker.close();

            // Act
            CompletableFuture<String> late = worker.submit(() -> "never");

            // Assert
            assertThat(late).isCompletedExceptionally();
            assertThatThrownBy(late::join).hasCauseInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    class Execute {

        @Test
        @DisplayName("runs work without a result in order, reports its failure and goes on")
        void runsInOrderAndGoesOnAfterFailure() {
            // Arrange
            List<String> calls = new CopyOnWriteArrayList<>();

            // Act
            CompletableFuture<Void> returned = worker.execute(() -> {
                calls.add("first");
                throw new IllegalStateException("disk is full");
            });
            worker.execute(() -> calls.add("second"));

            // Assert
            assertThat(worker.submit(() -> List.copyOf(calls)).join()).containsExactly("first", "second");
            assertThat(returned).isCompletedExceptionally();
        }
    }

    @Nested
    class IsWorkerThread {

        @Test
        @DisplayName("knows whether the calling thread is running its job, also when the job runs inline")
        void knowsWhetherTheCallingThreadIsRunningTheJob() {
            // Arrange
            DatabaseWorker inline = DatabaseWorkers.inline();

            // Act
            boolean outside = worker.isWorkerThread();
            boolean inWorker = worker.submit(worker::isWorkerThread).join();
            boolean afterWork = worker.isWorkerThread();
            boolean inInline = inline.submit(inline::isWorkerThread).join();
            boolean nestedInline = inline.submit(() -> inline.submit(inline::isWorkerThread).join() && inline.isWorkerThread())
                    .join();
            boolean inlineOutside = inline.isWorkerThread();

            // Assert
            assertThat(outside).isFalse();
            assertThat(inWorker).isTrue();
            assertThat(afterWork).isFalse();
            assertThat(inInline).isTrue();
            assertThat(nestedInline).as("still true after a nested job inline").isTrue();
            assertThat(inlineOutside).isFalse();
        }
    }

    @Nested
    class Call {

        @Test
        @DisplayName("call gives the result of the work and waits for it")
        void givesTheResultAndWaits() {
            // Act
            String result = worker.call(() -> "value");

            // Assert
            assertThat(result).isEqualTo("value");
        }

        @Test
        @DisplayName("call rethrows a failure of the work as it was thrown, not wrapped")
        void rethrowsFailureUnwrapped() {
            // Act & Assert
            assertThatThrownBy(() -> worker.call(() -> {
                throw new IllegalStateException("disk is full");
            })).isExactlyInstanceOf(IllegalStateException.class).hasMessage("disk is full");
        }

        @Test
        @DisplayName("call fails at once after the worker is closed")
        void failsAtOnceAfterClose() {
            // Arrange
            worker.close();

            // Act & Assert
            assertThatThrownBy(() -> worker.call(() -> "never")).isExactlyInstanceOf(IllegalStateException.class);
        }

        @Test
        @Timeout(10)
        @DisplayName("call throws at once when called from a completion callback of a job")
        void throwsInsteadOfWaitingWhenCalledFromCompletionCallback() {
            // Arrange: the job waits until the callback is attached, so the callback runs when the job completes
            CompletableFuture<Object> seen = new CompletableFuture<>();
            CountDownLatch attached = new CountDownLatch(1);
            CompletableFuture<String> job = worker.submit(() -> {
                await(attached);
                return "value";
            });
            job.whenComplete((ignored, failure) -> {
                try {
                    seen.complete(worker.call(() -> "never"));
                } catch (IllegalStateException refused) {
                    seen.completeExceptionally(refused);
                }
            });
            attached.countDown();

            // Act & Assert
            assertThatThrownBy(() -> seen.orTimeout(5, TimeUnit.SECONDS).join())
                    .isInstanceOf(CompletionException.class)
                    .hasMessageContaining("would wait for itself");
        }

        @Test
        @Timeout(10)
        @DisplayName("call throws at once instead of waiting for itself when called from a job")
        void throwsInsteadOfWaitingForItselfWhenCalledFromJob() {
            // Arrange
            CompletableFuture<Object> nested = worker.submit(() -> worker.call(() -> "never"));

            // Act & Assert
            assertThatThrownBy(() -> nested.orTimeout(5, TimeUnit.SECONDS).join())
                    .isInstanceOf(CompletionException.class)
                    .hasMessageContaining("would wait for itself");
        }

        @Test
        @Timeout(10)
        @DisplayName("call throws at once instead of running inline when called from an inline job")
        void throwsInsteadOfRunningInlineWhenCalledFromInlineJob() {
            // Arrange
            DatabaseWorker inline = DatabaseWorkers.inline();

            // Act & Assert
            assertThatThrownBy(() -> inline.call(() -> inline.call(() -> "never")))
                    .isExactlyInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("would wait for itself");
        }
    }

    /** A thread that has taken everything it was given, and begins it when the test says so. */
    private static final class HeldThread extends AbstractExecutorService {

        private final List<Runnable> taken = new ArrayList<>();

        @Override
        public void execute(Runnable command) {
            taken.add(command);
        }

        @Override
        public void shutdown() {
            // what was taken goes on
        }

        @Override
        public List<Runnable> shutdownNow() {
            return List.of(); // nothing is in the queue any more
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return false;
        }
    }

    private static void awaitUninterruptibly(CountDownLatch latch) {
        boolean done = false;
        while (!done) {
            try {
                done = latch.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
                // goes on waiting
            }
        }
    }
}
