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
        void beginPendingSession_ShouldStartALoadingLogin() {
            var login = pending();

            assertThat(coordinator.getReadiness(player))
                    .isEqualTo(new PlayerDataReadiness(login.generation(), LOADING));
            assertThat(coordinator.currentSession(player)).isEmpty();
        }

        @Test
        void beginPendingSession_ShouldRefuse_WhenPlayerIsOnline() {
            online();

            assertThat(coordinator.beginPendingSession(player)).isEmpty();
        }

        @Test
        void beginPendingSession_ShouldSupersedeAnOlderPendingLogin() {
            var older = pending();

            var newer = pending();

            assertThat(newer.generation()).isGreaterThan(older.generation());
            assertThat(coordinator.isStillCurrent(player, older.generation())).isFalse();
        }

        @Test
        void beginPendingSession_ShouldRegisterTheGenerationBeforeQueuedWorkStarts() {
            var login = pending();

            boolean currentInQueue = coordinator.enqueue(player, () -> CompletableFuture.completedFuture(
                    coordinator.isStillCurrent(player, login.generation()))).join();

            assertThat(currentInQueue).isTrue();
        }

        @Test
        void activate_ShouldPutThePendingLoginOnline() {
            var login = pending();

            assertThat(coordinator.activate(player)).contains(login);
            assertThat(coordinator.beginPendingSession(player)).isEmpty();
        }

        @Test
        void activate_ShouldFindNothing_WhenThePendingLoginWasAbandoned() {
            coordinator.abandon(pending());

            assertThat(coordinator.activate(player)).isEmpty();
        }

        @Test
        void abandon_ShouldTakeThePendingLoginOffline() {
            var login = pending();

            assertThat(coordinator.abandon(login)).isTrue();

            assertThat(coordinator.isStillCurrent(player, login.generation())).isFalse();
            assertThat(coordinator.getReadiness(player).state()).isEqualTo(UNAVAILABLE);
        }

        @Test
        void abandon_ShouldIgnoreAnOnlineLogin() {
            var login = online();

            assertThat(coordinator.abandon(login)).isFalse();
            assertThat(coordinator.activate(player)).isEmpty();
        }

        @Test
        void abandon_ShouldIgnoreAnOlderLogin() {
            var older = pending();
            var newer = pending();

            assertThat(coordinator.abandon(older)).isFalse();
            assertThat(coordinator.isStillCurrent(player, newer.generation())).isTrue();
        }
    }

    @Nested
    class CurrentLogin {

        @Test
        void applyIfCurrent_ShouldRun_WhilePendingOrOnline() {
            var login = pending();
            assertThat(coordinator.applyIfCurrent(login, () -> { })).isTrue();

            coordinator.activate(player);
            assertThat(coordinator.applyIfCurrent(login, () -> { })).isTrue();
        }

        @Test
        void applyIfCurrent_ShouldNotRun_AfterLogout() {
            var login = online();
            PlayerLogins.leave(coordinator, player);

            assertThat(coordinator.applyIfCurrent(login, () -> {
                throw new AssertionError("an offline login must not change data");
            })).isFalse();
        }

        @Test
        void currentSession_ShouldBeEmpty_UntilTheOnlineLoginPublishedItsData() {
            var login = pending();
            coordinator.activate(player);
            assertThat(coordinator.currentSession(player)).isEmpty();

            coordinator.applyLoadedData(login, () -> { });

            assertThat(coordinator.currentSession(player)).contains(login);
        }

        @Test
        void currentSession_ShouldBeEmpty_WhileTheLoginIsStillPending() {
            var login = pending();
            coordinator.applyLoadedData(login, () -> { });

            assertThat(coordinator.currentSession(player)).isEmpty();
        }
    }

    @Nested
    class CacheOwnership {

        @Test
        void oldLogin_ShouldOwnTheCache_UntilTheNewLoginPublishes() {
            var first = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);
            var second = pending();
            assertThat(coordinator.applyIfSameSession(first, () -> { })).isTrue();

            coordinator.applyLoadedData(second, () -> { });

            assertThat(coordinator.applyIfSameSession(first, () -> { })).isFalse();
            assertThat(coordinator.applyIfSameSession(second, () -> { })).isTrue();
        }

        @Test
        void failedPublication_ShouldKeepTheOldOwner() {
            var first = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);
            var second = pending();

            assertThatThrownBy(() -> coordinator.applyLoadedData(second, () -> {
                throw new IllegalStateException("load failed");
            })).isInstanceOf(IllegalStateException.class);

            assertThat(coordinator.applyIfSameSession(first, () -> { })).isTrue();
        }

        @Test
        void stalePublication_ShouldNeitherRunNorTakeOwnership() {
            var older = pending();
            var newer = pending();

            boolean applied = coordinator.applyLoadedData(older, () -> {
                throw new AssertionError("stale publication ran");
            });

            assertThat(applied).isFalse();
            assertThat(coordinator.applyIfSameSession(older, () -> { })).isFalse();
            assertThat(coordinator.isStillCurrent(player, newer.generation())).isTrue();
        }
    }

    @Nested
    class Readiness {

        @Test
        void completePostLoad_ShouldMarkReady_AfterTheChecksRan() {
            var login = loadedAndOnline();

            boolean completed = coordinator.completePostLoad(login, () ->
                    assertThat(readiness()).as("still loading while checks run").isEqualTo(LOADING));

            assertThat(completed).isTrue();
            assertThat(readiness()).isEqualTo(READY);
        }

        @Test
        void completePostLoad_ShouldWait_UntilTheDataIsPublished() {
            var login = pending();
            coordinator.activate(player);

            assertThat(coordinator.completePostLoad(login, failIfRun())).isFalse();
            assertThat(readiness()).isEqualTo(LOADING);
        }

        @Test
        void completePostLoad_ShouldWait_UntilThePlayerJoined() {
            var login = pending();
            coordinator.applyLoadedData(login, () -> { });

            assertThat(coordinator.completePostLoad(login, failIfRun())).isFalse();
        }

        @Test
        void completePostLoad_ShouldSkip_AFailedLogin() {
            var login = loadedAndOnline();
            coordinator.markFailed(login);

            assertThat(coordinator.completePostLoad(login, failIfRun())).isFalse();
            assertThat(readiness()).isEqualTo(FAILED);
        }

        @Test
        void completePostLoad_ShouldStayLoading_WhenTheChecksThrow() {
            var login = loadedAndOnline();

            assertThatThrownBy(() -> coordinator.completePostLoad(login, () -> {
                throw new IllegalStateException("unlock failed");
            })).isInstanceOf(IllegalStateException.class);

            assertThat(readiness()).isEqualTo(LOADING);
        }

        @Test
        void markFailed_ShouldNotDowngradeAReadyLogin() {
            var login = ready();

            assertThat(coordinator.markFailed(login)).isFalse();
            assertThat(readiness()).isEqualTo(READY);
        }

        @Test
        void markFailed_ShouldNotTouchAnOfflineLogin() {
            var login = loadedAndOnline();
            PlayerLogins.leave(coordinator, player);

            assertThat(coordinator.markFailed(login)).isFalse();
            assertThat(readiness()).isEqualTo(UNAVAILABLE);
        }

        @Test
        void staleCallbacks_ShouldNotChangeTheNewerLogin() {
            var older = pending();
            var newer = pending();

            coordinator.markFailed(older);
            coordinator.completePostLoad(older, failIfRun());

            assertThat(coordinator.getReadiness(player))
                    .isEqualTo(new PlayerDataReadiness(newer.generation(), LOADING));
        }

        @Test
        void getReadiness_ShouldBeUnavailable_AfterLogoutAndForUnknownPlayers() {
            var login = ready();

            PlayerLogins.leave(coordinator, player);

            assertThat(coordinator.getReadiness(player))
                    .isEqualTo(new PlayerDataReadiness(login.generation(), UNAVAILABLE));
            assertThat(coordinator.getReadiness(UUID.randomUUID()))
                    .isEqualTo(new PlayerDataReadiness(0, UNAVAILABLE));
        }
    }

    @Nested
    class Unloading {

        @Test
        void applyIfInactive_ShouldUnloadAndForget_AnAbandonedLogin() {
            var login = pending();
            coordinator.abandon(login);

            assertThat(coordinator.applyIfInactive(login, () -> true, () -> { })).isTrue();
            assertThat(coordinator.getReadiness(player).generation()).isZero();
        }

        @Test
        void applyIfInactive_ShouldKeepTheEntry_WhenTheConditionRefuses() {
            var login = online();
            PlayerLogins.leave(coordinator, player);

            assertThat(coordinator.applyIfInactive(login, () -> false, failIfRun())).isFalse();
            assertThat(coordinator.getReadiness(player).generation()).isEqualTo(login.generation());
        }

        @Test
        void applyIfInactive_ShouldNotUnload_WhenANewLoginStartedMeanwhile() {
            var ended = online();
            PlayerLogins.leave(coordinator, player);
            pending();

            assertThat(coordinator.applyIfInactive(ended, () -> true, failIfRun())).isFalse();
        }
    }

    @Nested
    class OperationQueue {

        @Test
        void endSessionAndEnqueue_ShouldQueueTheNextLoginsLoadBehindTheLogout() {
            var login = online();
            CompletableFuture<Void> logoutWork = new CompletableFuture<>();
            var logout = coordinator.endSessionAndEnqueue(player, ended -> logoutWork);
            var nextLogin = pending();

            var load = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("loaded"));

            assertThat(logout.session()).isEqualTo(login);
            assertThat(load).as("the next login waits for the logout").isNotDone();
            logoutWork.complete(null);
            assertThat(load.join()).isEqualTo("loaded");
            assertThat(coordinator.isStillCurrent(player, nextLogin.generation())).isTrue();
        }

        @Test
        void enqueue_ShouldStartTheNextOperation_AfterAFailure() {
            var failed = coordinator.enqueue(player, () -> {
                throw new IllegalStateException("database unavailable");
            });

            var next = coordinator.enqueue(player, () -> CompletableFuture.completedFuture("saved"));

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
