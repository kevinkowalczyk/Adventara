package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class SaveAllTest {

    @Nested
    class OnWorker {

        @Test
        void savesEveryItemAndDoesNotThrowWhenAllSucceed() {
            // Arrange
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            List<UUID> saved = new ArrayList<>();
            var worker = DatabaseWorkers.inline();

            // Act
            SaveAll.onWorker(worker, () -> List.of(first, second), player -> player, saved::add,
                    (player, failure) -> { }, "unused");

            // Assert
            assertThat(saved).containsExactly(first, second);
        }

        @Test
        void collectsAndSavesTheItemsInsideAWorkerJob() {
            // Arrange
            UUID player = UUID.randomUUID();
            var worker = DatabaseWorkers.inline();
            List<Boolean> collectedOnWorker = new ArrayList<>();
            List<Boolean> savedOnWorker = new ArrayList<>();

            // Act
            SaveAll.onWorker(worker,
                    () -> {
                        collectedOnWorker.add(worker.isWorkerThread());
                        return List.of(player);
                    },
                    item -> item,
                    item -> savedOnWorker.add(worker.isWorkerThread()),
                    (item, failure) -> { },
                    "unused");

            // Assert
            assertThat(collectedOnWorker).containsExactly(true);
            assertThat(savedOnWorker).containsExactly(true);
        }

        @Test
        void attemptsEveryItemAfterAFailureAndAggregatesAllFailures() {
            // Arrange
            UUID failingFirst = UUID.randomUUID();
            UUID successful = UUID.randomUUID();
            UUID failingLast = UUID.randomUUID();
            IllegalArgumentException firstFailure = new IllegalArgumentException("first");
            IllegalArgumentException lastFailure = new IllegalArgumentException("last");
            List<UUID> attempted = new ArrayList<>();
            Map<UUID, RuntimeException> failures = Map.of(failingFirst, firstFailure, failingLast, lastFailure);
            var worker = DatabaseWorkers.inline();

            // Act
            Throwable thrown = catchThrowable(() -> SaveAll.onWorker(worker,
                    () -> List.of(failingFirst, successful, failingLast),
                    player -> player,
                    player -> {
                        attempted.add(player);
                        if (failures.containsKey(player)) {
                            throw failures.get(player);
                        }
                    },
                    (player, failure) -> { },
                    "Failed to save test data for one or more players"));

            // Assert
            assertThat(thrown)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Failed to save test data for one or more players");
            assertThat(thrown.getSuppressed()).containsExactly(firstFailure, lastFailure);
            assertThat(attempted).containsExactly(failingFirst, successful, failingLast);
        }

        @Test
        void logsEachFailureExactlyOnceWithItsPlayer() {
            // Arrange
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            RuntimeException firstFailure = new IllegalStateException("first");
            RuntimeException secondFailure = new IllegalStateException("second");
            Map<UUID, RuntimeException> failures = Map.of(first, firstFailure, second, secondFailure);
            List<Map.Entry<UUID, Exception>> logged = new ArrayList<>();
            var worker = DatabaseWorkers.inline();

            // Act
            Throwable thrown = catchThrowable(() -> SaveAll.onWorker(worker,
                    () -> List.of(first, second),
                    player -> player,
                    player -> {
                        throw failures.get(player);
                    },
                    (player, failure) -> logged.add(Map.entry(player, failure)),
                    "failed"));

            // Assert
            assertThat(thrown).isInstanceOf(IllegalStateException.class);
            assertThat(logged).containsExactly(Map.entry(first, firstFailure), Map.entry(second, secondFailure));
        }

        @Test
        void doesNothingForAnEmptyBatch() {
            // Arrange
            List<UUID> saved = new ArrayList<>();
            var worker = DatabaseWorkers.inline();

            // Act
            SaveAll.onWorker(worker, () -> List.<UUID>of(), player -> player, saved::add, (player, failure) -> { }, "unused");

            // Assert
            assertThat(saved).isEmpty();
        }
    }
}
