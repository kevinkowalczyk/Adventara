package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.FAILED;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter.EncounterPlayerSessionEndParticipantAdapter;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.ManualExecutor;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlayerDataPersistenceServiceTest {

    private final UUID player = UUID.randomUUID();

    private PlayerDataLifecycleFixture lifecycle = PlayerDataLifecycleFixture.create();
    private PlayerLoadCoordinator coordinator = lifecycle.coordinator;
    private PlayerDataPersistenceService persistence = lifecycle.persistence;
    private PlayerDataCache dirtyFlags = lifecycle.dirtyFlags;
    private FakePlayerDataPart quests = lifecycle.quests;
    private FakePlayerDataPart skills = lifecycle.skills;

    @Nested
    class Save {

        @Test
        void marksThePlayerClean() {
            // Arrange
            dirtyFlags.markDirty(player);

            // Act
            var saved = persistence.save(player).join();

            // Assert
            assertThat(saved).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.saves()).isOne();
            assertThat(skills.saves()).isOne();
        }

        @Test
        void keepsThePlayerDirtyWhenDataChangesWhileSaving() {
            // Arrange
            dirtyFlags.markDirty(player);
            skills.duringNextSave(() -> dirtyFlags.markDirty(player));

            // Act
            var saved = persistence.save(player).join();

            // Assert
            assertThat(saved).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isTrue();
        }

        @Test
        void stopsAndKeepsThePlayerDirtyWhenAPartFails() {
            // Arrange
            dirtyFlags.markDirty(player);
            quests.failNextSave();

            // Act
            var saved = persistence.save(player).join();

            // Assert
            assertThat(saved).isFalse();
            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(skills.saves()).as("parts after the failing one").isZero();
        }

        @Test
        void succeedsOnRetryAfterAFailedSave() {
            // Arrange
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.save(player).join();

            // Act
            var retried = persistence.save(player).join();

            // Assert
            assertThat(retried).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).as("an online player stays loaded").isFalse();
        }

        @Test
        void runsOnTheDatabaseExecutor() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            dirtyFlags.markDirty(player);

            // Act
            CompletableFuture<Boolean> save = persistence.save(player);

            // Assert
            assertThat(quests.saves()).isZero();

            // Act
            database.runNext();

            // Assert
            assertThat(save.join()).isTrue();
        }

        @Test
        void savesTheOthersWhenOnePlayerFails() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            dirtyFlags.markDirty(failingPlayer);
            dirtyFlags.markDirty(player);
            quests.failSavesOf(failingPlayer);

            // Act
            persistence.saveDirtyPlayers().join();

            // Assert
            assertThat(dirtyFlags.isDirty(failingPlayer)).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
        }
    }

    @Nested
    class Logout {

        @Test
        void savesAndUnloads() {
            // Arrange
            onlineWithUnsavedChanges();

            // Act
            persistence.saveAndRemove(player).join();

            // Assert
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void keepsTheDataLoadedWhenTheSaveFails() {
            // Arrange
            onlineWithUnsavedChanges();
            quests.failNextSave();

            // Act & Assert
            assertThatThrownBy(() -> persistence.saveAndRemove(player).join())
                    .isInstanceOf(CompletionException.class);

            // Assert
            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(quests.isUnloaded()).isFalse();
        }

        @Test
        void unloadsWhenItRetriesAFailedLogoutSave() {
            // Arrange
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();

            // Act
            var retried = persistence.save(player).join();

            // Assert
            assertThat(retried).isTrue();
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void waitsForARunningAutosave() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();

            // Act
            CompletableFuture<Boolean> autosave = persistence.save(player);
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);
            database.runNext();

            // Assert
            assertThat(autosave.join()).isTrue();
            assertThat(logout).isNotDone();

            // Act
            database.runNext();
            logout.join();

            // Assert
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void savesButDoesNotUnloadWhenThePlayerLogsInAgainMeanwhile() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();

            // Act
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);
            coordinator.beginPendingSession(player).orElseThrow();
            database.runNext();
            logout.join();

            // Assert
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).isFalse();
        }

        @Test
        void savesButDoesNotUnloadForAnAutosaveWhileTheLogoutIsPending() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();
            CompletableFuture<Boolean> autosave = persistence.save(player);
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);

            // Act
            database.runNext();

            // Assert
            assertThat(autosave.join()).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).as("the logout has not unloaded yet").isFalse();
            assertThat(logout).isNotDone();

            // Act
            database.runAll();

            // Assert
            assertThat(logout.isDone()).isTrue();
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void unloadsOnAnAutosaveAfterAFailedLogout() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();
            quests.failNextSave();
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);
            CompletableFuture<Boolean> autosave = persistence.save(player);

            // Act
            database.runAll();

            // Assert
            assertThat(logout).isCompletedExceptionally();
            assertThat(autosave.join()).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }
    }

    @Nested
    class LogoutWhileOutcomesPend {

        @Test
        void keepsTheLoginOwningTheCacheUntilItsEncounterOutcomeIsApplied() {
            // Arrange
            ManualExecutor database = new ManualExecutor();
            var login = coordinator.beginPendingSession(player).orElseThrow();
            coordinator.activate(player);
            coordinator.applyLoadedData(login, () -> { });
            dirtyFlags.markDirty(player);
            CompletableFuture<Void> outcomesPending = new CompletableFuture<>();
            EncounterSessionTermination encounters = mock(EncounterSessionTermination.class);
            when(encounters.stopForPlayer(player, login.generation())).thenReturn(outcomesPending);
            var service = new PlayerDataPersistenceService(
                    coordinator, List.of(quests),
                    List.of(new EncounterPlayerSessionEndParticipantAdapter(encounters)),
                    dirtyFlags, DatabaseWorkers.manual(database));
            AtomicBoolean outcomeApplied = new AtomicBoolean();

            // Act
            CompletableFuture<Boolean> autosave = service.save(player);
            CompletableFuture<Void> logout = service.saveAndRemove(player);
            database.runNext();
            boolean outcomeAccepted = coordinator.applyIfSameSession(login, () -> outcomeApplied.set(true));
            outcomesPending.complete(null);
            database.runAll();

            // Assert
            assertThat(autosave.join()).isTrue();
            assertThat(outcomeAccepted).as("the outcome of the logging-out login must still apply").isTrue();
            assertThat(outcomeApplied).isTrue();
            assertThat(logout.isDone()).isTrue();
        }
    }

    @Nested
    class SessionEndParticipants {

        @Test
        void awaitsEveryParticipantEvenWhenOneThrows() {
            // Arrange
            var login = coordinator.beginPendingSession(player).orElseThrow();
            coordinator.activate(player);
            coordinator.applyLoadedData(login, () -> { });
            dirtyFlags.markDirty(player);
            PlayerSessionEndParticipant throwing = mock(PlayerSessionEndParticipant.class);
            when(throwing.beforeLogoutSave(player, login.generation()))
                    .thenThrow(new IllegalStateException("cannot stop"));
            CompletableFuture<Void> slowWork = new CompletableFuture<>();
            PlayerSessionEndParticipant slow = mock(PlayerSessionEndParticipant.class);
            when(slow.beforeLogoutSave(player, login.generation())).thenReturn(slowWork);
            var service = new PlayerDataPersistenceService(coordinator, List.of(quests),
                    List.of(throwing, slow), dirtyFlags, DatabaseWorkers.inline());

            // Act
            CompletableFuture<Void> logout = service.saveAndRemove(player);

            // Assert
            assertThat(logout).isNotDone();

            // Act
            slowWork.complete(null);

            // Assert
            assertThat(logout).isCompletedExceptionally();
            assertThat(quests.saves()).isZero();
            assertThat(quests.isUnloaded()).isFalse();
            assertThat(dirtyFlags.isDirty(player)).isTrue();
        }
    }

    @Nested
    class Load {

        @Test
        void publishesOnlyTheNewestLogin() {
            // Arrange
            FakePlayerDataPart.HeldLoad firstQuests = quests.holdNextLoad();

            // Act
            var firstLoad = PlayerLogins.load(persistence, pendingLogin());
            var secondLoad = PlayerLogins.load(persistence, pendingLogin());
            firstQuests.complete();

            // Assert
            assertThat(firstLoad.join()).isFalse();
            assertThat(secondLoad.join()).isTrue();
            assertThat(quests.appliedLoads()).containsExactly(2);
            assertThat(skills.appliedLoads()).containsExactly(2);
        }

        @Test
        void marksTheLoginFailedWhenAPartCannotBeRead() {
            // Arrange
            quests.failNextLoad();

            // Act & Assert
            assertThatThrownBy(() -> PlayerLogins.load(persistence, pendingLogin()).join())
                    .isInstanceOf(CompletionException.class);

            // Assert
            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            assertThat(skills.failedLoadNotifications()).isOne();
            assertThat(skills.isLoaded()).as("all parts are published together or not at all").isFalse();
        }

        @Test
        void ignoresAFailureOfASupersededLogin() {
            // Arrange
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();

            // Act
            var olderLoad = PlayerLogins.load(persistence, pendingLogin());
            var newerLoad = PlayerLogins.load(persistence, pendingLogin());
            olderQuests.fail();

            // Assert
            assertThat(olderLoad).isCompletedExceptionally();
            assertThat(newerLoad.join()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
        }

        @Test
        void adoptsUnsavedDataWhenThePreviousLogoutCouldNotSave() {
            // Arrange
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();

            // Act
            var reload = PlayerLogins.load(persistence, pendingLogin()).join();

            // Assert
            assertThat(reload).isTrue();
            assertThat(quests.appliedLoads())
                    .as("the database is older than the cache, so it is not read")
                    .isEmpty();
        }
    }

    @Nested
    class AbandonedLogin {

        @Test
        void removesWhatTheLoadPublished() {
            // Arrange
            var login = pendingLogin();
            PlayerLogins.load(persistence, login).join();
            coordinator.abandon(login);

            // Act
            persistence.unloadAbandoned(login).join();

            // Assert
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void runsAfterTheLoadAndKeepsItFromPublishing() {
            // Arrange
            FakePlayerDataPart.HeldLoad heldQuests = quests.holdNextLoad();
            var login = pendingLogin();

            // Act
            var load = PlayerLogins.load(persistence, login);
            coordinator.abandon(login);
            var unload = persistence.unloadAbandoned(login);
            heldQuests.complete();

            // Assert
            assertThat(load.join()).isFalse();

            // Act
            unload.join();

            // Assert
            assertThat(quests.isLoaded()).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void keepsUnsavedDataOfThePreviousLogin() {
            // Arrange
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();
            var login = pendingLogin();
            coordinator.abandon(login);

            // Act
            persistence.unloadAbandoned(login).join();

            // Assert
            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(quests.isUnloaded()).isFalse();
        }
    }

    @Nested
    class Reconcile {

        @Test
        void runsReconcileOnceWhileTheLoginIsStillCurrent() {
            // Arrange
            var login = pendingLogin();
            AtomicInteger reconciles = new AtomicInteger();

            // Act
            var loaded = persistence.load(login, reconciles::incrementAndGet).join();

            // Assert
            assertThat(loaded).isTrue();
            assertThat(reconciles).hasValue(1);
        }

        @Test
        void doesNotReconcileWhenTheDataWasNotApplied() {
            // Arrange
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();

            // Act
            var olderLoad = persistence.load(pendingLogin(), failIfRun());
            var newerLoad = PlayerLogins.load(persistence, pendingLogin());
            olderQuests.complete();

            // Assert
            assertThat(olderLoad.join()).isFalse();
            assertThat(newerLoad.join()).isTrue();
        }

        @Test
        void doesNotReconcileWhenANewerLoginStartsBeforeReconcileRuns() {
            // Arrange
            ManualExecutor database = useManualDatabase();
            AtomicInteger reconciles = new AtomicInteger();

            // Act
            var load = persistence.load(pendingLogin(), reconciles::incrementAndGet);
            pendingLogin();
            database.runNext();

            // Assert
            assertThat(reconciles).hasValue(0);
            assertThat(load.join()).isFalse();
        }

        @Test
        void returnsFalseWhenTheLoginIsAbandonedWhileReconcileRuns() {
            // Arrange
            var login = pendingLogin();
            AtomicBoolean reconciled = new AtomicBoolean();

            // Act
            var load = persistence.load(login, () -> {
                reconciled.set(true);
                coordinator.abandon(login);
            });

            // Assert
            assertThat(load.join()).isFalse();
            assertThat(reconciled).isTrue();
        }

        @Test
        void failsWithoutMarkingTheLoginFailedWhenReconcileThrows() {
            // Act
            var load = persistence.load(pendingLogin(), () -> {
                throw new IllegalStateException("statuses cannot be stored");
            });

            // Assert
            assertThatThrownBy(load::join).isInstanceOf(CompletionException.class);
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
            assertThat(quests.failedLoadNotifications()).isZero();
        }

        @Test
        @Timeout(10)
        void doesNotBlockANewLoginWhileReconcileRuns() throws Exception {
            // Arrange
            var login = pendingLogin();
            CountDownLatch workStarted = new CountDownLatch(1);
            CountDownLatch finishWork = new CountDownLatch(1);
            ExecutorService workers = Executors.newFixedThreadPool(2);
            try {
                // Act
                var running = workers.submit(() -> persistence.load(login, () -> {
                    workStarted.countDown();
                    awaitQuietly(finishWork);
                }).join());

                // Assert
                assertThat(workStarted.await(5, TimeUnit.SECONDS)).isTrue();

                // Act
                var newLogin = workers.submit(this::pendingLoginOnOtherThread);

                // Assert
                assertThat(newLogin.get(1, TimeUnit.SECONDS).generation())
                        .isGreaterThan(login.generation());

                // Act
                finishWork.countDown();

                // Assert
                assertThat(running.get(5, TimeUnit.SECONDS)).isFalse();
            } finally {
                finishWork.countDown();
                workers.shutdownNow();
                workers.awaitTermination(5, TimeUnit.SECONDS);
            }
        }

        private PlayerLoadCoordinator.Session pendingLoginOnOtherThread() {
            return pendingLogin();
        }
    }

    // ------------------------------------------------------------ starting points

    private PlayerLoadCoordinator.Session pendingLogin() {
        return coordinator.beginPendingSession(player).orElseThrow();
    }

    /** In the world and changed something since the last save. */
    private void onlineWithUnsavedChanges() {
        PlayerLogins.join(coordinator, player);
        dirtyFlags.markDirty(player);
    }

    private ManualExecutor useManualDatabase() {
        ManualExecutor database = new ManualExecutor();
        lifecycle = PlayerDataLifecycleFixture.withManualDatabase(database);
        coordinator = lifecycle.coordinator;
        persistence = lifecycle.persistence;
        dirtyFlags = lifecycle.dirtyFlags;
        quests = lifecycle.quests;
        skills = lifecycle.skills;
        return database;
    }

    private static Runnable failIfRun() {
        return () -> {
            throw new AssertionError("must not run");
        };
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("timed out");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}
