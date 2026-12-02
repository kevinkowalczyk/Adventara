package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TestPlatformTaskSchedulerTest {

    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();

    @Test
    void executeAsync_ShouldWaitUntilTheTestRunsPendingTasks() {
        // Arrange
        AtomicInteger executions = new AtomicInteger();

        // Act
        scheduler.executeAsync(executions::incrementAndGet);
        int beforeRunning = executions.get();
        scheduler.runPendingTasks();
        scheduler.runPendingTasks();

        // Assert
        assertThat(beforeRunning).as("async submission must not run inline").isZero();
        assertThat(executions.get()).as("one-shot work must run exactly once").isEqualTo(1);
    }

    @Test
    void scheduleAsync_ShouldRunOnlyOnceTheDelayHasElapsed() {
        // Arrange
        AtomicInteger executions = new AtomicInteger();
        scheduler.scheduleAsync(Duration.ofSeconds(5), executions::incrementAndGet);

        // Act
        scheduler.advanceTimeBy(Duration.ofSeconds(4));
        int beforeDeadline = executions.get();
        scheduler.advanceTimeBy(Duration.ofSeconds(1));
        scheduler.advanceTimeBy(Duration.ofSeconds(10));

        // Assert
        assertThat(beforeDeadline).isZero();
        assertThat(executions.get()).isEqualTo(1);
    }

    @Test
    void scheduleAsync_ShouldRespectNanosecondDelaysAndZeroDelay() {
        // Arrange
        List<String> events = new ArrayList<>();
        scheduler.scheduleAsync(Duration.ofNanos(1), () -> events.add("delayed"));
        scheduler.scheduleAsync(Duration.ZERO, () -> events.add("immediate"));

        // Act
        scheduler.runPendingTasks();
        List<String> atStart = List.copyOf(events);
        scheduler.advanceTimeBy(Duration.ofNanos(1));

        // Assert
        assertThat(atStart).containsExactly("immediate");
        assertThat(events).containsExactly("immediate", "delayed");
    }

    @Test
    void scheduleAsyncAtFixedRate_ShouldRunAtEachDueTimeAcrossOneClockAdvance() {
        // Arrange
        AtomicInteger executions = new AtomicInteger();
        TaskHandle handle = scheduler.scheduleAsyncAtFixedRate(
                Duration.ofSeconds(2), Duration.ofSeconds(3), executions::incrementAndGet);

        // Act
        scheduler.advanceTimeBy(Duration.ofSeconds(8));
        int beforeCancellation = executions.get();
        handle.cancel();
        scheduler.advanceTimeBy(Duration.ofSeconds(10));

        // Assert
        assertThat(beforeCancellation).as("the runs at 2, 5 and 8 seconds must all execute").isEqualTo(3);
        assertThat(executions.get()).isEqualTo(3);
        assertThat(handle.isCancelled()).isTrue();
    }

    @Test
    void cancel_ShouldPreventPendingTasksWithoutAffectingOtherTasks() {
        // Arrange
        List<String> events = new ArrayList<>();
        TaskHandle cancelled = scheduler.executeAsync(() -> events.add("cancelled"));
        scheduler.executeAsync(() -> events.add("other"));

        // Act
        cancelled.cancel();
        cancelled.cancel();
        scheduler.runPendingTasks();

        // Assert
        assertThat(cancelled.isCancelled()).isTrue();
        assertThat(events).containsExactly("other");
    }

    @Test
    void cancel_ShouldNotMarkACompletedTaskAsCancelled() {
        // Arrange
        TaskHandle handle = scheduler.executeAsync(() -> {});
        scheduler.runPendingTasks();

        // Act
        handle.cancel();

        // Assert
        assertThat(handle.isCancelled()).as("cancelling cannot undo completed work").isFalse();
    }

    @Test
    void cancel_ShouldStopFutureRunsWhenARepeatingTaskCancelsItself() {
        // Arrange
        AtomicInteger executions = new AtomicInteger();
        AtomicReference<TaskHandle> handle = new AtomicReference<>();
        handle.set(scheduler.scheduleAsyncAtFixedRate(Duration.ZERO, Duration.ofSeconds(1), () -> {
            executions.incrementAndGet();
            handle.get().cancel();
        }));

        // Act
        scheduler.advanceTimeBy(Duration.ofSeconds(10));

        // Assert
        assertThat(executions.get()).isEqualTo(1);
        assertThat(handle.get().isCancelled()).isTrue();
    }

    @Test
    void advanceTimeBy_ShouldRunTasksScheduledFromAnExecutingTaskAtTheirOwnDeadline() {
        // Arrange
        List<String> events = new ArrayList<>();
        scheduler.scheduleAsync(Duration.ofSeconds(2), () -> {
            events.add("first");
            scheduler.scheduleAsync(Duration.ofSeconds(1), () -> events.add("nested"));
        });
        scheduler.scheduleAsync(Duration.ofSeconds(4), () -> events.add("last"));

        // Act
        scheduler.advanceTimeBy(Duration.ofSeconds(4));

        // Assert
        assertThat(events).containsExactly("first", "nested", "last");
    }

    @Test
    void advanceTimeBy_ShouldPropagateTaskFailuresToTheTest() {
        // Arrange
        scheduler.executeAsync(() -> { throw new IllegalStateException("task failed"); });

        // Act / Assert
        assertThatThrownBy(scheduler::runPendingTasks)
                .isInstanceOf(IllegalStateException.class).hasMessage("task failed");
    }

    @Test
    void scheduling_ShouldRejectNegativeDelaysAndNonPositivePeriods() {
        // Arrange
        Runnable task = () -> {};

        // Act / Assert
        assertThatThrownBy(() -> scheduler.scheduleAsync(Duration.ofNanos(-1), task))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsyncAtFixedRate(Duration.ofNanos(-1), Duration.ofSeconds(1), task))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsyncAtFixedRate(Duration.ZERO, Duration.ZERO, task))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsyncAtFixedRate(Duration.ZERO, Duration.ofNanos(-1), task))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> scheduler.advanceTimeBy(Duration.ofNanos(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void scheduling_ShouldRejectMissingArgumentsAndOverflowingDurations() {
        // Arrange
        Runnable task = () -> {};

        // Act / Assert
        assertThatThrownBy(() -> scheduler.executeAsync(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsync(null, task)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsync(Duration.ofSeconds(Long.MAX_VALUE), task))
                .isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> scheduler.scheduleAsyncAtFixedRate(Duration.ZERO, null, task))
                .isInstanceOf(NullPointerException.class);
    }
}
