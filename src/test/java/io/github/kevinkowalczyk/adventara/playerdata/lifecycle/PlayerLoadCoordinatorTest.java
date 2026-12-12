package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.FAILED;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerLoadCoordinatorTest {

    private final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
    private final UUID player = UUID.randomUUID();

    @Nested
    class PendingLogin {

        @Test
        void startsALoadingLogin() {
            // Act
            var login = pending();

            // Assert
            assertThat(coordinator.getReadiness(player))
                    .isEqualTo(new PlayerDataReadiness(login.generation(), LOADING));
            assertThat(coordinator.currentSession(player)).isEmpty();
        }

        @Test
        void refusesWhenPlayerIsOnline() {
            // Arrange
            online();

            // Act
            var login = coordinator.beginPendingSession(player);

            // Assert
            assertThat(login).isEmpty();
        }

        @Test
        void supersedesAnOlderPendingLogin() {
            // Arrange
            var older = pending();

            // Act
            var newer = pending();

            // Assert
            assertThat(newer.generation()).isGreaterThan(older.generation());
            assertThat(coordinator.isStillCurrent(player, older.generation())).isFalse();
        }

        @Test
        void registersTheGenerationBeforeQueuedWorkStarts() {
            // Arrange
            var login = pending();

            // Act
            boolean currentInQueue = coordinator.enqueue(player, () -> CompletableFuture.completedFuture(
                    coordinator.isStillCurrent(player, login.generation()))).join();

            // Assert
            assertThat(currentInQueue).isTrue();
        }

        @Test
        void putsThePendingLoginOnline() {
            // Arrange
            var login = pending();

            // Act
            var activated = coordinator.activate(player);

            // Assert
            assertThat(activated).contains(login);

            // Act
            var pendingAgain = coordinator.beginPendingSession(player);

            // Assert
            assertThat(pendingAgain).isEmpty();
        }

        @Test
        void findsNothingWhenThePendingLoginWasAbandoned() {
            // Arrange
            coordinator.abandon(pending());

            // Act
            var activated = coordinator.activate(player);

            // Assert
            assertThat(activated).isEmpty();
        }

        @Test
        void takesThePendingLoginOffline() {
            // Arrange
            var login = pending();

            // Act
            var abandoned = coordinator.abandon(login);

            // Assert
            assertThat(abandoned).isTrue();
            assertThat(coordinator.isStillCurrent(player, login.generation())).isFalse();
            assertThat(coordinator.getReadiness(player).state()).isEqualTo(UNAVAILABLE);
        }

        @Test
        void ignoresAnOnlineLogin() {
            // Arrange
            var login = online();

            // Act
            var abandoned = coordinator.abandon(login);

            // Assert
            assertThat(abandoned).isFalse();

            // Act
            var activated = coordinator.activate(player);

            // Assert
            assertThat(activated).isEmpty();
        }

        @Test
        void ignoresAnOlderLogin() {
            // Arrange
            var older = pending();
            var newer = pending();

            // Act
            var abandoned = coordinator.abandon(older);

            // Assert
            assertThat(abandoned).isFalse();
            assertThat(coordinator.isStillCurrent(player, newer.generation())).isTrue();
        }
    }

    @Nested
    class CurrentLogin {

        @Test
        void runsWhilePendingOrOnline() {
            // Arrange
            var login = pending();

            // Act
            var appliedWhilePending = coordinator.applyIfCurrent(login, () -> { });

            // Assert
            assertThat(appliedWhilePending).isTrue();

            // Act
            coordinator.activate(player);
            var appliedWhileOnline = coordinator.applyIfCurrent(login, () -> { });

            // Assert
            assertThat(appliedWhileOnline).isTrue();
        }

        @Test
        void doesNotRunAfterLogout() {
            // Arrange
            var login = online();
            PlayerLogins.leave(coordinator, player);

            // Act
            var applied = coordinator.applyIfCurrent(login, () -> {
                throw new AssertionError("an offline login must not change data");
            });

            // Assert
            assertThat(applied).isFalse();
        }

        @Test
        void isEmptyUntilTheOnlineLoginPublishedItsData() {
            // Arrange
            var login = pending();
            coordinator.activate(player);

            // Act
            var before = coordinator.currentSession(player);

            // Assert
            assertThat(before).isEmpty();

            // Act
            coordinator.applyLoadedData(login, () -> { });
            var after = coordinator.currentSession(player);

            // Assert
            assertThat(after).contains(login);
        }

        @Test
        void isEmptyWhileTheLoginIsStillPending() {
            // Arrange
            var login = pending();
            coordinator.applyLoadedData(login, () -> { });

            // Act
            var session = coordinator.currentSession(player);

            // Assert
            assertThat(session).isEmpty();
        }
    }

    @Nested
    class CacheOwnership {

        @Test
        void oldLoginOwnsTheCacheUntilTheNewLoginPublishes() {
            // Arrange
            var first = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);
            var second = pending();

            // Act
            var firstOwnedBefore = coordinator.applyIfSameSession(first, () -> { });

            // Assert
            assertThat(firstOwnedBefore).isTrue();

            // Act
            coordinator.applyLoadedData(second, () -> { });
            var firstOwnedAfter = coordinator.applyIfSameSession(first, () -> { });
            var secondOwnedAfter = coordinator.applyIfSameSession(second, () -> { });

            // Assert
            assertThat(firstOwnedAfter).isFalse();
            assertThat(secondOwnedAfter).isTrue();
        }

        @Test
        void keepsTheOldOwnerWhenPublicationFails() {
            // Arrange
            var first = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);
            var second = pending();

            // Act & Assert
            assertThatThrownBy(() -> coordinator.applyLoadedData(second, () -> {
                throw new IllegalStateException("load failed");
            })).isInstanceOf(IllegalStateException.class);

            // Act
            var firstStillOwns = coordinator.applyIfSameSession(first, () -> { });

            // Assert
            assertThat(firstStillOwns).isTrue();
        }

        @Test
        void stalePublicationNeitherRunsNorTakesOwnership() {
            // Arrange
            var older = pending();
            var newer = pending();

            // Act
            boolean applied = coordinator.applyLoadedData(older, () -> {
                throw new AssertionError("stale publication ran");
            });
            var olderOwns = coordinator.applyIfSameSession(older, () -> { });

            // Assert
            assertThat(applied).isFalse();
            assertThat(olderOwns).isFalse();
            assertThat(coordinator.isStillCurrent(player, newer.generation())).isTrue();
        }
    }

    @Nested
    class Readiness {

        @Test
        void marksReadyAfterTheChecksRan() {
            // Arrange
            var login = loadedAndOnline();

            // Act
            boolean completed = coordinator.completePostLoad(login, () ->
                    assertThat(readiness()).as("still loading while checks run").isEqualTo(LOADING));

            // Assert
            assertThat(completed).isTrue();
            assertThat(readiness()).isEqualTo(READY);
        }

        @Test
        void waitsUntilTheDataIsPublished() {
            // Arrange
            var login = pending();
            coordinator.activate(player);

            // Act
            var completed = coordinator.completePostLoad(login, failIfRun());

            // Assert
            assertThat(completed).isFalse();
            assertThat(readiness()).isEqualTo(LOADING);
        }

        @Test
        void waitsUntilThePlayerJoined() {
            // Arrange
            var login = pending();
            coordinator.applyLoadedData(login, () -> { });

            // Act
            var completed = coordinator.completePostLoad(login, failIfRun());

            // Assert
            assertThat(completed).isFalse();
        }

        @Test
        void skipsAFailedLogin() {
            // Arrange
            var login = loadedAndOnline();
            coordinator.markFailed(login);

            // Act
            var completed = coordinator.completePostLoad(login, failIfRun());

            // Assert
            assertThat(completed).isFalse();
            assertThat(readiness()).isEqualTo(FAILED);
        }

        @Test
        void staysLoadingWhenTheChecksThrow() {
            // Arrange
            var login = loadedAndOnline();

            // Act & Assert
            assertThatThrownBy(() -> coordinator.completePostLoad(login, () -> {
                throw new IllegalStateException("unlock failed");
            })).isInstanceOf(IllegalStateException.class);

            // Assert
            assertThat(readiness()).isEqualTo(LOADING);
        }

        @Test
        void doesNotDowngradeAReadyLogin() {
            // Arrange
            var login = ready();

            // Act
            var downgraded = coordinator.markFailed(login);

            // Assert
            assertThat(downgraded).isFalse();
            assertThat(readiness()).isEqualTo(READY);
        }

        @Test
        void doesNotTouchAnOfflineLogin() {
            // Arrange
            var login = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);

            // Act
            var marked = coordinator.markFailed(login);

            // Assert
            assertThat(marked).isFalse();
            assertThat(readiness()).isEqualTo(UNAVAILABLE);
        }

        @Test
        void staleCallbacksDoNotChangeTheNewerLogin() {
            // Arrange
            var older = pending();
            var newer = pending();

            // Act
            coordinator.markFailed(older);
            coordinator.completePostLoad(older, failIfRun());

            // Assert
            assertThat(coordinator.getReadiness(player))
                    .isEqualTo(new PlayerDataReadiness(newer.generation(), LOADING));
        }

        @Test
        void isUnavailableAfterLogoutAndForUnknownPlayers() {
            // Arrange
            var login = ready();
            PlayerLogins.leave(coordinator, player);

            // Act
            var knownPlayer = coordinator.getReadiness(player);
            var unknownPlayer = coordinator.getReadiness(UUID.randomUUID());

            // Assert
            assertThat(knownPlayer)
                    .isEqualTo(new PlayerDataReadiness(login.generation(), UNAVAILABLE));
            assertThat(unknownPlayer)
                    .isEqualTo(new PlayerDataReadiness(0, UNAVAILABLE));
        }
    }

    @Nested
    class Unloading {

        @Test
        void unloadsAndForgetsAnAbandonedLogin() {
            // Arrange
            var login = pending();
            coordinator.abandon(login);

            // Act
            var unloaded = coordinator.applyIfInactive(login, () -> true, () -> { });

            // Assert
            assertThat(unloaded).isTrue();
            assertThat(coordinator.getReadiness(player).generation()).isZero();
        }

        @Test
        void keepsTheEntryWhenTheConditionRefuses() {
            // Arrange
            var login = online();
            PlayerLogins.leave(coordinator, player);

            // Act
            var unloaded = coordinator.applyIfInactive(login, () -> false, failIfRun());

            // Assert
            assertThat(unloaded).isFalse();
            assertThat(coordinator.getReadiness(player).generation()).isEqualTo(login.generation());
        }

        @Test
        void doesNotUnloadWhenANewLoginStartedMeanwhile() {
            // Arrange
            var ended = online();
            PlayerLogins.leave(coordinator, player);
            pending();

            // Act
            var unloaded = coordinator.applyIfInactive(ended, () -> true, failIfRun());

            // Assert
            assertThat(unloaded).isFalse();
        }

        @Test
        void refusesTheRetryUnloadWhileTheLogoutIsPending() {
            // Arrange
            var login = online();
            CompletableFuture<Void> logoutWork = new CompletableFuture<>();
            coordinator.endSessionAndEnqueue(player, ended -> logoutWork);

            // Act
            var unloaded = coordinator.applyIfInactive(player, () -> true, failIfRun());

            // Assert
            assertThat(unloaded).isFalse();
            assertThat(coordinator.getReadiness(player).generation()).isEqualTo(login.generation());
        }

        @Test
        void allowsTheRetryUnloadOnceAFailedLogoutFinished() {
            // Arrange
            online();
            CompletableFuture<Void> logoutWork = new CompletableFuture<>();
            coordinator.endSessionAndEnqueue(player, ended -> logoutWork);
            logoutWork.completeExceptionally(new IllegalStateException("save failed"));

            // Act
            var unloaded = coordinator.applyIfInactive(player, () -> true, () -> { });

            // Assert
            assertThat(unloaded).isTrue();
            assertThat(coordinator.getReadiness(player).generation()).isZero();
        }

        @Test
        void allowsTheRetryUnloadOnceALogoutThatThrewSynchronouslyFinished() {
            // Arrange
            online();
            coordinator.endSessionAndEnqueue(player, ended -> {
                throw new IllegalStateException("logout could not start");
            });

            // Act
            var unloaded = coordinator.applyIfInactive(player, () -> true, () -> { });

            // Assert
            assertThat(unloaded).isTrue();
        }
    }

    @Nested
    class OperationQueue {

        @Test
        void queuesTheNextLoginsLoadBehindTheLogout() {
            // Arrange
            var login = online();
            CompletableFuture<Void> logoutWork = new CompletableFuture<>();

            // Act
            var logout = coordinator.endSessionAndEnqueue(player, ended -> logoutWork);
            var nextLogin = pending();
            var load = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("loaded"));

            // Assert
            assertThat(logout.session()).isEqualTo(login);
            assertThat(load).as("the next login waits for the logout").isNotDone();

            // Act
            logoutWork.complete(null);

            // Assert
            assertThat(load.join()).isEqualTo("loaded");
            assertThat(coordinator.isStillCurrent(player, nextLogin.generation())).isTrue();
        }

        @Test
        void startsTheNextOperationAfterAFailure() {
            // Act
            var failed = coordinator.enqueue(player, () -> {
                throw new IllegalStateException("database unavailable");
            });
            var next = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("saved"));

            // Assert
            assertThat(failed).isCompletedExceptionally();
            assertThat(next.join()).isEqualTo("saved");
        }
    }

    // ------------------------------------------------------------ starting points

    private PlayerLoadCoordinator.Session pending() {
        return coordinator.beginPendingSession(player).orElseThrow();
    }

    private PlayerLoadCoordinator.Session online() {
        var login = pending();
        coordinator.activate(player);
        return login;
    }

    private PlayerLoadCoordinator.Session loadedAndOnline() {
        var login = online();
        coordinator.applyLoadedData(login, () -> { });
        return login;
    }

    private PlayerLoadCoordinator.Session ready() {
        var login = loadedAndOnline();
        coordinator.completePostLoad(login, () -> { });
        return login;
    }

    private PlayerDataReadinessState readiness() {
        return coordinator.getReadiness(player).state();
    }

    private static Runnable failIfRun() {
        return () -> {
            throw new AssertionError("must not run");
        };
    }
}
