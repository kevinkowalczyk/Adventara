package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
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

    @Test
    void readiness_ShouldStayLoadingUntilCurrentCacheIsAdoptedAndPostLoadCompletes() {
        // Arrange
        UUID player = UUID.randomUUID();
        var session = coordinator.beginSession(player);

        // Act
        boolean readyBeforeData = coordinator.completePostLoad(session, () -> {
            throw new AssertionError("post-load work must not run before cache adoption");
        });
        PlayerDataReadiness loading = coordinator.getReadiness(player);
        coordinator.applyLoadedData(session, () -> { });
        boolean readyAfterData = coordinator.completePostLoad(session, () -> { });
        boolean failedAfterReady = coordinator.markFailed(session);

        // Assert
        assertThat(readyBeforeData)
                .as("a session without adopted player caches cannot become ready")
                .isFalse();
        assertThat(loading.state()).isEqualTo(PlayerDataReadinessState.LOADING);
        assertThat(readyAfterData).isTrue();
        assertThat(failedAfterReady)
                .as("a completed readiness state cannot be downgraded")
                .isFalse();
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.READY));
    }

    @Test
    void staleReadyAndFailedCallbacks_ShouldNotChangeNewGenerationReadiness() {
        // Arrange
        UUID player = UUID.randomUUID();
        var oldSession = coordinator.beginSession(player);
        coordinator.applyLoadedData(oldSession, () -> { });
        var currentSession = coordinator.beginSession(player);

        // Act
        boolean staleFailureApplied = coordinator.markFailed(oldSession);
        boolean staleReadyApplied = coordinator.completePostLoad(oldSession, () -> {
            throw new AssertionError("stale post-load work must not run");
        });
        boolean currentFailureApplied = coordinator.markFailed(currentSession);
        boolean lateCurrentReadyApplied = coordinator.completePostLoad(currentSession, () -> {
            throw new AssertionError("failed post-load work must not run");
        });

        // Assert
        assertThat(staleFailureApplied).isFalse();
        assertThat(staleReadyApplied).isFalse();
        assertThat(currentFailureApplied).isTrue();
        assertThat(lateCurrentReadyApplied).isFalse();
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(
                        currentSession.generation(), PlayerDataReadinessState.FAILED));
    }

    @Test
    void readiness_ShouldBeIndependentBetweenPlayersAndUnavailableAfterLogout() {
        // Arrange
        UUID readyPlayer = UUID.randomUUID();
        UUID loadingPlayer = UUID.randomUUID();
        var readySession = coordinator.beginSession(readyPlayer);
        var loadingSession = coordinator.beginSession(loadingPlayer);
        coordinator.applyLoadedData(readySession, () -> { });
        coordinator.completePostLoad(readySession, () -> { });

        // Act
        coordinator.endCurrentSession(readyPlayer);

        // Assert
        assertThat(coordinator.getReadiness(readyPlayer))
                .isEqualTo(new PlayerDataReadiness(
                        readySession.generation(), PlayerDataReadinessState.UNAVAILABLE));
        assertThat(coordinator.getReadiness(loadingPlayer))
                .isEqualTo(new PlayerDataReadiness(
                        loadingSession.generation(), PlayerDataReadinessState.LOADING));
        assertThat(coordinator.getReadiness(UUID.randomUUID()))
                .isEqualTo(new PlayerDataReadiness(0, PlayerDataReadinessState.UNAVAILABLE));
    }

    @Test
    void completePostLoad_ShouldKeepReadinessLoadingDuringActionAndMarkReadyAfterward() {
        // Arrange
        UUID player = UUID.randomUUID();
        var session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });

        // Act
        boolean completed = coordinator.completePostLoad(session, () ->
                assertThat(coordinator.getReadiness(player).state())
                        .isEqualTo(PlayerDataReadinessState.LOADING));

        // Assert
        assertThat(completed).isTrue();
        assertThat(coordinator.getReadiness(player))
                .isEqualTo(new PlayerDataReadiness(session.generation(), PlayerDataReadinessState.READY));
    }

    @Test
    void completePostLoad_ShouldSkipStaleFailedAndUnadoptedSessions() {
        // Arrange
        UUID stalePlayer = UUID.randomUUID();
        var staleSession = coordinator.beginSession(stalePlayer);
        coordinator.applyLoadedData(staleSession, () -> { });
        coordinator.beginSession(stalePlayer);

        UUID failedPlayer = UUID.randomUUID();
        var failedSession = coordinator.beginSession(failedPlayer);
        coordinator.applyLoadedData(failedSession, () -> { });
        coordinator.markFailed(failedSession);

        UUID unadoptedPlayer = UUID.randomUUID();
        var unadoptedSession = coordinator.beginSession(unadoptedPlayer);

        // Act
        boolean staleCompleted = coordinator.completePostLoad(staleSession, () -> {
            throw new AssertionError("stale post-load work must not run");
        });
        boolean failedCompleted = coordinator.completePostLoad(failedSession, () -> {
            throw new AssertionError("failed post-load work must not run");
        });
        boolean unadoptedCompleted = coordinator.completePostLoad(unadoptedSession, () -> {
            throw new AssertionError("post-load work must wait for cache adoption");
        });

        // Assert
        assertThat(staleCompleted).isFalse();
        assertThat(failedCompleted).isFalse();
        assertThat(unadoptedCompleted).isFalse();
        assertThat(coordinator.getReadiness(unadoptedPlayer).state())
                .isEqualTo(PlayerDataReadinessState.LOADING);
    }

    @Test
    void completePostLoad_WhenActionFails_ShouldRemainLoadingUntilMarkedFailed() {
        // Arrange
        UUID player = UUID.randomUUID();
        var session = coordinator.beginSession(player);
        coordinator.applyLoadedData(session, () -> { });

        // Act
        assertThatThrownBy(() -> coordinator.completePostLoad(session, () -> {
            throw new IllegalStateException("unlock failed");
        })).isInstanceOf(IllegalStateException.class);

        // Assert
        assertThat(coordinator.getReadiness(player).state())
                .isEqualTo(PlayerDataReadinessState.LOADING);
        assertThat(coordinator.markFailed(session)).isTrue();
        assertThat(coordinator.getReadiness(player).state())
                .isEqualTo(PlayerDataReadinessState.FAILED);
    }

    @Test
    void endSessionAndEnqueue_ShouldQueueARejoinLoadBehindTheLogoutWork() {
        // Arrange
        UUID player = UUID.randomUUID();
        var login = coordinator.beginSession(player);
        CompletableFuture<Void> logoutWork = new CompletableFuture<>();
        var logout = coordinator.endSessionAndEnqueue(player, ended -> logoutWork);

        // Act
        var rejoin = coordinator.beginSession(player);
        var load = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("loaded"));

        // Assert
        assertThat(logout.session()).isEqualTo(login);
        assertThat(load).as("the rejoin load waits for the logout work").isNotDone();
        logoutWork.complete(null);
        assertThat(load.join()).isEqualTo("loaded");
        assertThat(coordinator.isStillCurrent(player, rejoin.generation())).isTrue();
    }

    @Test
    void enqueue_ShouldStartTheNextOperationAfterAFailure() {
        // Arrange
        UUID player = UUID.randomUUID();
        var failed = coordinator.enqueue(player, () -> {
            throw new IllegalStateException("database unavailable");
        });

        // Act
        var next = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("saved"));

        // Assert
        assertThat(failed).isCompletedExceptionally();
        assertThat(next.join()).isEqualTo("saved");
    }
}
