package io.github.kevinkowalczyk.adventara.bukkit.coalescing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TaskTicketRegistryTest {

    private final TaskTicketRegistry<String> registry = new TaskTicketRegistry<>();

    @Test
    void releasingAnOldTicketAfterCancellationPreservesANewPendingTicket() {
        // Arrange
        TaskTicketRegistry.Ticket oldTicket = registry.acquire("player").orElseThrow();
        registry.cancel("player");
        TaskTicketRegistry.Ticket newTicket = registry.acquire("player").orElseThrow();

        // Act
        registry.release("player", oldTicket);

        // Assert
        assertThat(registry.acquire("player")).isEmpty();

        // Act
        registry.release("player", newTicket);

        // Assert
        assertThat(registry.acquire("player")).isPresent();
    }

    @Test
    void releasingATicketForRejectedEnqueueAllowsAnotherAttempt() {
        // Arrange
        TaskTicketRegistry.Ticket rejectedTicket = registry.acquire("player").orElseThrow();

        // Act
        registry.releaseUnlessScheduled("player", rejectedTicket, false);

        // Assert
        assertThat(registry.acquire("player")).isPresent();
    }
}
