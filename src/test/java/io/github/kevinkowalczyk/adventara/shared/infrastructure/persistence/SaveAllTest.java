package io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence;

import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

            // Act & Assert
            assertThatThrownBy(() -> SaveAll.onWorker(worker,
                    () -> List.of(failingFirst, successful, failingLast),
                    player -> player,
                    player -> {
                        attempted.add(player);
                        if (failures.containsKey(player)) {
                            throw failures.get(player);
                        }
                    },
                    (player, failure) -> { },
                    "Failed to save test data for one or more players"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Failed to save test data for one or more players")
                    .satisfies(thrown -> assertThat(thrown.getSuppressed())
                            .containsExactly(firstFailure, lastFailure));
            assertThat(attempted).containsExactly(failingFirst, successful, failingLast);
        }

        @Test
        void logsEachFailureWithItsPlayer() {
            // Arrange
            UUID failing = UUID.randomUUID();
            RuntimeException failure = new IllegalStateException("broken");
            Map<UUID, Exception> logged = new LinkedHashMap<>();
            var worker = DatabaseWorkers.inline();

            // Act & Assert
            assertThatThrownBy(() -> SaveAll.onWorker(worker,
                    () -> List.of(failing),
                    player -> player,
                    player -> {
                        throw failure;
                    },
                    logged::put,
                    "failed"))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(logged).containsExactly(Map.entry(failing, failure));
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
