package io.github.kevinkowalczyk.adventara.bukkit.coalescing;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TaskTicketRegistryTest {

    private final TaskTicketRegistry<String> registry = new TaskTicketRegistry<>();

    @Test
    void releasingAnOldTicketAfterCancellationPreservesANewPendingTicket() {
        TaskTicketRegistry.Ticket oldTicket = registry.acquire("player").orElseThrow();
        registry.cancel("player");
        TaskTicketRegistry.Ticket newTicket = registry.acquire("player").orElseThrow();

        registry.release("player", oldTicket);

        assertThat(registry.acquire("player")).isEmpty();
        registry.release("player", newTicket);
        assertThat(registry.acquire("player")).isPresent();
    }

    @Test
    void releasingATicketForRejectedEnqueueAllowsAnotherAttempt() {
        TaskTicketRegistry.Ticket rejectedTicket = registry.acquire("player").orElseThrow();

        registry.releaseUnlessScheduled("player", rejectedTicket, false);

        assertThat(registry.acquire("player")).isPresent();
    }
}
