package io.github.kevinkowalczyk.adventara.playerdata.application.service;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.READY;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.UNAVAILABLE;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class PlayerLoginServiceTest {

    private static final Duration SHORT_TIMEOUT = Duration.ofMillis(50);

    private final UUID player = UUID.randomUUID();
    private final PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private final PlayerLoginService logins = lifecycle.logins;
    private final PlayerLoginService shortTimeoutLogins = new PlayerLoginService(
            lifecycle.coordinator, lifecycle.persistence, lifecycle.loader, SHORT_TIMEOUT);
    private final FakePlayerDataPart quests = lifecycle.quests;
    private final ExecutorService background = Executors.newCachedThreadPool();

    @AfterEach
    void stopBackground() {
        background.shutdownNow();
    }

    @Nested
    class PreLogin {

        @Test
        void loadBeforeJoin_ShouldLoadAndReconcile_WithoutPuttingThePlayerOnline() {
            assertThat(logins.loadBeforeJoin(player)).isEqualTo(LoginResult.LOADED);

            assertThat(quests.isLoaded()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
            assertThat(lifecycle.coordinator.currentSession(player)).isEmpty();
        }

        @Test
        void loadBeforeJoin_ShouldRefuse_WhilePlayerIsOnline() {
            lifecycle.onlinePlayer(player);

            assertThat(logins.loadBeforeJoin(player)).isEqualTo(LoginResult.ALREADY_ONLINE);
        }

        @Test
        void loadBeforeJoin_ShouldFailAndCleanUp_WhenTheLoadFails() {
            quests.failNextLoad();

            assertThat(logins.loadBeforeJoin(player)).isEqualTo(LoginResult.FAILED);

            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(logins.loadBeforeJoin(player)).as("the player can try again")
                    .isEqualTo(LoginResult.LOADED);
        }

        @Test
        void loadBeforeJoin_ShouldTimeOutAndDiscardTheLateLoad_WhenLoadingTakesTooLong() {
            FakePlayerDataPart.HeldLoad slowQuests = quests.holdNextLoad();

            assertThat(shortTimeoutLogins.loadBeforeJoin(player)).isEqualTo(LoginResult.TIMED_OUT);
            slowQuests.complete();

            assertThat(quests.isLoaded()).as("late result is discarded").isFalse();
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void loadBeforeJoin_ShouldFailAndRestoreTheInterruptFlag_WhenTheWaitingThreadIsInterrupted() {
            quests.holdNextLoad();
            Thread.currentThread().interrupt();

            LoginResult result = shortTimeoutLogins.loadBeforeJoin(player);

            assertThat(Thread.interrupted()).as("interrupt flag is restored").isTrue();
            assertThat(result).isEqualTo(LoginResult.FAILED);
        }

        @Test
        void loadBeforeJoin_ShouldFail_WhenANewerConnectionWon() throws Exception {
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();
            CompletableFuture<LoginResult> older = CompletableFuture.supplyAsync(
                    () -> logins.loadBeforeJoin(player), background);
            awaitTrue(() -> quests.loadsStarted() == 1);
            long olderGeneration = lifecycle.coordinator.getReadiness(player).generation();

            CompletableFuture<LoginResult> newer = CompletableFuture.supplyAsync(
                    () -> logins.loadBeforeJoin(player), background);
            awaitTrue(() -> lifecycle.coordinator.getReadiness(player).generation() != olderGeneration);

            olderQuests.complete();

            assertThat(older.get(5, TimeUnit.SECONDS)).isEqualTo(LoginResult.FAILED);
            assertThat(newer.get(5, TimeUnit.SECONDS)).isEqualTo(LoginResult.LOADED);
            assertThat(quests.appliedLoads()).containsExactly(2);
        }
    }

    @Nested
    class Join {

        @Test
        void join_ShouldContinueTheLoadedLogin() {
            lifecycle.loadedLogin(player);

            assertThat(logins.join(player)).isTrue();
            lifecycle.scheduler.runPlayerTasks();

            assertThat(lifecycle.readiness(player)).isEqualTo(READY);
        }

        @Test
        void join_ShouldFail_WithoutAPreLogin() {
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void loadedLogin_ShouldBeAbandoned_WhenNoJoinFollowsWithinTheGracePeriod() {
            lifecycle.loadedLogin(player);

            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD);

            assertThat(quests.isUnloaded()).isTrue();
            assertThat(logins.join(player)).isFalse();
        }

        @Test
        void gracePeriod_ShouldNotAffectAPlayerWhoJoinedInTime() {
            lifecycle.loadedLogin(player);
            logins.join(player);

            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD.plus(Duration.ofSeconds(1)));

            assertThat(quests.isUnloaded()).isFalse();
            assertThat(lifecycle.coordinator.currentSession(player)).isPresent();
        }
    }

    /** Waits for background work to reach a state; the test fails instead of hanging. */
    private static void awaitTrue(BooleanSupplier condition) throws TimeoutException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new TimeoutException("condition not reached within 5 s");
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        }
    }
}
