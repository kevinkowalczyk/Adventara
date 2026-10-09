package de.htwsaar.stl.adventara.playerdata.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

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

    @Test
    void cacheOwnership_ShouldRemainWithTheOldLoginUntilNewDataIsPublished() {
        // Arrange
        UUID player = UUID.randomUUID();
        var first = coordinator.beginSession(player);
        coordinator.applyLoadedData(first, () -> { });
        coordinator.endCurrentSession(player);
        var second = coordinator.beginSession(player);
        // Act
        boolean oldBefore = coordinator.applyIfSameSession(first, () -> { });
        var loading = coordinator.currentSession(player);
        coordinator.applyLoadedData(second, () -> { });
        boolean oldAfter = coordinator.applyIfSameSession(first, () -> { });
        // Assert
        assertThat(oldBefore).isTrue();
        assertThat(loading).isEmpty();
        assertThat(oldAfter).isFalse();
        assertThat(coordinator.currentSession(player)).contains(second);
    }

    @Test
    void failedCachePublication_ShouldNotAdoptTheNewGeneration() {
        // Arrange
        UUID player = UUID.randomUUID();
        var first = coordinator.beginSession(player);
        coordinator.applyLoadedData(first, () -> { });
        var second = coordinator.beginSession(player);
        // Act / Assert
        assertThatThrownBy(() -> coordinator.applyLoadedData(second, () -> {
            throw new IllegalStateException("load failed");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(coordinator.currentSession(player)).isEmpty();
        assertThat(coordinator.applyIfSameSession(first, () -> { })).isTrue();
    }

    @Test
    void staleCacheLoad_ShouldNotAdoptOwnershipOrRunItsAction() {
        // Arrange
        UUID player = UUID.randomUUID();
        var first = coordinator.beginSession(player);
        var second = coordinator.beginSession(player);
        // Act
        boolean applied = coordinator.applyLoadedData(first, () -> {
            throw new AssertionError("stale publication ran");
        });
        coordinator.applyLoadedData(second, () -> { });
        // Assert
        assertThat(applied).isFalse();
        assertThat(coordinator.currentSession(player)).contains(second);
    }
}
