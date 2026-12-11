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
        void loadsAndReconcilesWithoutPuttingThePlayerOnline() {
            // Act
            var result = logins.loadBeforeJoin(player);

            // Assert
            assertThat(result).isEqualTo(LoginResult.LOADED);
            assertThat(quests.isLoaded()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
            assertThat(lifecycle.coordinator.currentSession(player)).isEmpty();
        }

        @Test
        void refusesWhilePlayerIsOnline() {
            // Arrange
            lifecycle.onlinePlayer(player);

            // Act
            var result = logins.loadBeforeJoin(player);

            // Assert
            assertThat(result).isEqualTo(LoginResult.ALREADY_ONLINE);
        }

        @Test
        void failsAndCleansUpWhenTheLoadFails() {
            // Arrange
            quests.failNextLoad();

            // Act
            var result = logins.loadBeforeJoin(player);

            // Assert
            assertThat(result).isEqualTo(LoginResult.FAILED);
            assertThat(lifecycle.readiness(player)).isEqualTo(UNAVAILABLE);
            assertThat(quests.isUnloaded()).isTrue();

            // Act
            var retry = logins.loadBeforeJoin(player);

            // Assert
            assertThat(retry).as("the player can try again").isEqualTo(LoginResult.LOADED);
        }

        @Test
        void timesOutAndDiscardsTheLateLoadWhenLoadingTakesTooLong() {
            // Arrange
            FakePlayerDataPart.HeldLoad slowQuests = quests.holdNextLoad();

            // Act
            var result = shortTimeoutLogins.loadBeforeJoin(player);

            // Assert
            assertThat(result).isEqualTo(LoginResult.TIMED_OUT);

            // Act
            slowQuests.complete();

            // Assert
            assertThat(quests.isLoaded()).as("late result is discarded").isFalse();
            assertThat(quests.isUnloaded()).isTrue();

            // Act
            var joined = logins.join(player);

            // Assert
            assertThat(joined).isFalse();
        }

        @Test
        void failsAndRestoresTheInterruptFlagWhenTheWaitingThreadIsInterrupted() {
            // Arrange
            quests.holdNextLoad();
            Thread.currentThread().interrupt();

            // Act
            LoginResult result = shortTimeoutLogins.loadBeforeJoin(player);

            // Assert
            assertThat(Thread.interrupted()).as("interrupt flag is restored").isTrue();
            assertThat(result).isEqualTo(LoginResult.FAILED);
        }

        @Test
        void failsWhenANewerConnectionWon() throws Exception {
            // Arrange
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();

            // Act
            CompletableFuture<LoginResult> older = CompletableFuture.supplyAsync(
                    () -> logins.loadBeforeJoin(player), background);
            awaitTrue(() -> quests.loadsStarted() == 1);
            long olderGeneration = lifecycle.coordinator.getReadiness(player).generation();

            CompletableFuture<LoginResult> newer = CompletableFuture.supplyAsync(
                    () -> logins.loadBeforeJoin(player), background);
            awaitTrue(() -> lifecycle.coordinator.getReadiness(player).generation() != olderGeneration);

            olderQuests.complete();

            // Assert
            assertThat(older.get(5, TimeUnit.SECONDS)).isEqualTo(LoginResult.FAILED);
            assertThat(newer.get(5, TimeUnit.SECONDS)).isEqualTo(LoginResult.LOADED);
            assertThat(quests.appliedLoads()).containsExactly(2);
        }
    }

    @Nested
    class Join {

        @Test
        void continuesTheLoadedLogin() {
            // Arrange
            lifecycle.loadedLogin(player);

            // Act
            var joined = logins.join(player);

            // Assert
            assertThat(joined).isTrue();

            // Act
            lifecycle.scheduler.runPlayerTasks();

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(READY);
        }

        @Test
        void failsWithoutAPreLogin() {
            // Act
            var joined = logins.join(player);

            // Assert
            assertThat(joined).isFalse();
        }

        @Test
        void isAbandonedWhenNoJoinFollowsWithinTheGracePeriod() {
            // Arrange
            lifecycle.loadedLogin(player);

            // Act
            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD);

            // Assert
            assertThat(quests.isUnloaded()).isTrue();

            // Act
            var joined = logins.join(player);

            // Assert
            assertThat(joined).isFalse();
        }

        @Test
        void doesNotAffectAPlayerWhoJoinedInTime() {
            // Arrange
            lifecycle.loadedLogin(player);

            // Act
            logins.join(player);
            lifecycle.scheduler.advanceTimeBy(PlayerDataLoader.JOIN_GRACE_PERIOD.plus(Duration.ofSeconds(1)));

            // Assert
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
