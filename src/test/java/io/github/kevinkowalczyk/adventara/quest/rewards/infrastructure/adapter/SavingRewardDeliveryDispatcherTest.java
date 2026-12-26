package io.github.kevinkowalczyk.adventara.quest.rewards.infrastructure.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.QueuedPlayerTaskScheduler;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SavingRewardDeliveryDispatcherTest {

    private final UUID player = UUID.randomUUID();
    private final CompletableFuture<Boolean> save = new CompletableFuture<>();
    private final QueuedPlayerTaskScheduler scheduler = new QueuedPlayerTaskScheduler();
    private final List<String> calls = new ArrayList<>();
    private final SavingRewardDeliveryDispatcher dispatcher =
            new SavingRewardDeliveryDispatcher(ignored -> save, scheduler);

    @Nested
    class SaveThenDeliver {

        @Test
        void deliversInThePlayerContextOnlyAfterTheSave() {
            // Arrange
            start();
            int queuedBeforeSave = scheduler.queuedPlayerTasks();

            // Act
            save.complete(true);
            List<String> callsBeforePlayerTask = List.copyOf(calls);
            scheduler.runPlayerTasks();

            // Assert
            assertThat(queuedBeforeSave).isZero();
            assertThat(callsBeforePlayerTask).isEmpty();
            assertThat(calls).containsExactly("delivery");
        }

        @Test
        void doesNotDeliverWhenAPartWasNotSaved() {
            // Arrange
            start();

            // Act
            save.complete(false);
            scheduler.runPlayerTasks();

            // Assert
            assertThat(calls).containsExactly("notStarted");
        }

        @Test
        void doesNotDeliverWhenTheSaveThrows() {
            // Arrange
            start();

            // Act
            save.completeExceptionally(new IllegalStateException("database closed"));
            scheduler.runPlayerTasks();

            // Assert
            assertThat(calls).containsExactly("notStarted");
        }

        @Test
        void doesNotDeliverWhenThePlayerIsGone() {
            // Arrange
            scheduler.rejectPlayerTasks();
            start();

            // Act
            save.complete(true);

            // Assert
            assertThat(calls).containsExactly("notStarted");
        }
    }

    private void start() {
        dispatcher.saveThenDeliver(player, () -> calls.add("delivery"), () -> calls.add("notStarted"));
    }
}
