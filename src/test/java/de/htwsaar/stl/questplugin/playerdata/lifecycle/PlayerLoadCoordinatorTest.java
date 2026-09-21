package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerLoadCoordinatorTest {

    private final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();

    @Test
    void beginSession_ShouldRegisterGenerationBeforeQueuedActionStarts() {
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator.Session session = coordinator.beginSession(player);

        coordinator.enqueue(player, () -> {
            assertThat(coordinator.isStillCurrent(player, session.generation())).isTrue();
            return CompletableFuture.completedFuture(null);
        }).join();
    }

    @Test
    void newerLoad_ShouldInvalidatePreviousGeneration() {
        UUID player = UUID.randomUUID();
        PlayerLoadCoordinator.Session first = coordinator.beginSession(player);
        coordinator.beginSession(player);

        assertThat(coordinator.isStillCurrent(player, first.generation())).isFalse();
    }
}
