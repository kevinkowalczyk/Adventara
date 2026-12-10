package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.FAILED;
import static io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState.LOADING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.testsupport.FakePlayerDataPart;
import io.github.kevinkowalczyk.adventara.testsupport.ManualExecutor;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataLifecycleFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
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
        void save_ShouldMarkThePlayerClean() {
            dirtyFlags.markDirty(player);

            assertThat(persistence.save(player).join()).isTrue();

            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.saves()).isOne();
            assertThat(skills.saves()).isOne();
        }

        @Test
        void save_ShouldKeepThePlayerDirty_WhenDataChangesWhileSaving() {
            dirtyFlags.markDirty(player);
            skills.duringNextSave(() -> dirtyFlags.markDirty(player));

            assertThat(persistence.save(player).join()).isTrue();

            assertThat(dirtyFlags.isDirty(player)).isTrue();
        }

        @Test
        void save_ShouldStopAndKeepThePlayerDirty_WhenAPartFails() {
            dirtyFlags.markDirty(player);
            quests.failNextSave();

            assertThat(persistence.save(player).join()).isFalse();

            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(skills.saves()).as("parts after the failing one").isZero();
        }

        @Test
        void save_ShouldSucceedOnRetry_AfterAFailedSave() {
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.save(player).join();

            assertThat(persistence.save(player).join()).isTrue();

            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).as("an online player stays loaded").isFalse();
        }

        @Test
        void save_ShouldRunOnTheDatabaseExecutor() {
            ManualExecutor database = useManualDatabase();
            dirtyFlags.markDirty(player);

            CompletableFuture<Boolean> save = persistence.save(player);

            assertThat(quests.saves()).isZero();
            database.runNext();
            assertThat(save.join()).isTrue();
        }

        @Test
        void saveDirtyPlayers_ShouldSaveTheOthers_WhenOnePlayerFails() {
            UUID failingPlayer = UUID.randomUUID();
            dirtyFlags.markDirty(failingPlayer);
            dirtyFlags.markDirty(player);
            quests.failSavesOf(failingPlayer);

            persistence.saveDirtyPlayers().join();

            assertThat(dirtyFlags.isDirty(failingPlayer)).isTrue();
            assertThat(dirtyFlags.isDirty(player)).isFalse();
        }
    }

    @Nested
    class Logout {

        @Test
        void saveAndRemove_ShouldSaveAndUnload() {
            onlineWithUnsavedChanges();

            persistence.saveAndRemove(player).join();

            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void saveAndRemove_ShouldKeepTheDataLoaded_WhenTheSaveFails() {
            onlineWithUnsavedChanges();
            quests.failNextSave();

            assertThatThrownBy(() -> persistence.saveAndRemove(player).join())
                    .isInstanceOf(CompletionException.class);

            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(quests.isUnloaded()).isFalse();
        }

        @Test
        void autosave_ShouldUnload_WhenItRetriesAFailedLogoutSave() {
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();

            assertThat(persistence.save(player).join()).isTrue();

            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void saveAndRemove_ShouldWaitForARunningAutosave() {
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();
            CompletableFuture<Boolean> autosave = persistence.save(player);
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);

            database.runNext();

            assertThat(autosave.join()).isTrue();
            assertThat(logout).isNotDone();
            database.runNext();
            logout.join();
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void saveAndRemove_ShouldSaveButNotUnload_WhenThePlayerLogsInAgainMeanwhile() {
            ManualExecutor database = useManualDatabase();
            onlineWithUnsavedChanges();
            CompletableFuture<Void> logout = persistence.saveAndRemove(player);

            coordinator.beginPendingSession(player).orElseThrow();
            database.runNext();
            logout.join();

            assertThat(dirtyFlags.isDirty(player)).isFalse();
            assertThat(quests.isUnloaded()).isFalse();
        }
    }

    @Nested
    class Load {

        @Test
        void load_ShouldPublishOnlyTheNewestLogin() {
            FakePlayerDataPart.HeldLoad firstQuests = quests.holdNextLoad();
            var firstLoad = PlayerLogins.load(persistence, pendingLogin());
            var secondLoad = PlayerLogins.load(persistence, pendingLogin());

            firstQuests.complete();

            assertThat(firstLoad.join()).isFalse();
            assertThat(secondLoad.join()).isTrue();
            assertThat(quests.appliedLoads()).containsExactly(2);
            assertThat(skills.appliedLoads()).containsExactly(2);
        }

        @Test
        void load_ShouldMarkTheLoginFailed_WhenAPartCannotBeRead() {
            quests.failNextLoad();

            assertThatThrownBy(() -> PlayerLogins.load(persistence, pendingLogin()).join())
                    .isInstanceOf(CompletionException.class);

            assertThat(lifecycle.readiness(player)).isEqualTo(FAILED);
            assertThat(skills.failedLoadNotifications()).isOne();
            assertThat(skills.isLoaded()).as("all parts are published together or not at all").isFalse();
        }

        @Test
        void load_ShouldIgnoreAFailure_OfASupersededLogin() {
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();
            var olderLoad = PlayerLogins.load(persistence, pendingLogin());
            var newerLoad = PlayerLogins.load(persistence, pendingLogin());

            olderQuests.fail();

            assertThat(olderLoad).isCompletedExceptionally();
            assertThat(newerLoad.join()).isTrue();
            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
        }

        @Test
        void load_ShouldAdoptUnsavedData_WhenThePreviousLogoutCouldNotSave() {
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();

            var reload = PlayerLogins.load(persistence, pendingLogin()).join();

            assertThat(reload).isTrue();
            assertThat(quests.appliedLoads())
                    .as("the database is older than the cache, so it is not read")
                    .isEmpty();
        }
    }

    @Nested
    class AbandonedLogin {

        @Test
        void unloadAbandoned_ShouldRemoveWhatTheLoadPublished() {
            var login = pendingLogin();
            PlayerLogins.load(persistence, login).join();
            coordinator.abandon(login);

            persistence.unloadAbandoned(login).join();

            assertThat(quests.isUnloaded()).isTrue();
            assertThat(skills.isUnloaded()).isTrue();
        }

        @Test
        void unloadAbandoned_ShouldRunAfterTheLoad_AndKeepItFromPublishing() {
            FakePlayerDataPart.HeldLoad heldQuests = quests.holdNextLoad();
            var login = pendingLogin();
            var load = PlayerLogins.load(persistence, login);
            coordinator.abandon(login);
            var unload = persistence.unloadAbandoned(login);

            heldQuests.complete();

            assertThat(load.join()).isFalse();
            unload.join();
            assertThat(quests.isLoaded()).isFalse();
            assertThat(quests.isUnloaded()).isTrue();
        }

        @Test
        void unloadAbandoned_ShouldKeepUnsavedDataOfThePreviousLogin() {
            onlineWithUnsavedChanges();
            quests.failNextSave();
            persistence.saveAndRemove(player).exceptionally(ignored -> null).join();
            var login = pendingLogin();
            coordinator.abandon(login);

            persistence.unloadAbandoned(login).join();

            assertThat(dirtyFlags.isDirty(player)).isTrue();
            assertThat(quests.isUnloaded()).isFalse();
        }
    }

    @Nested
    class Reconcile {

        @Test
        void load_ShouldRunReconcileOnce_WhileTheLoginIsStillCurrent() {
            var login = pendingLogin();
            AtomicInteger reconciles = new AtomicInteger();

            assertThat(persistence.load(login, reconciles::incrementAndGet).join()).isTrue();

            assertThat(reconciles).hasValue(1);
        }

        @Test
        void load_ShouldNotReconcile_WhenTheDataWasNotApplied() {
            FakePlayerDataPart.HeldLoad olderQuests = quests.holdNextLoad();
            var olderLoad = persistence.load(pendingLogin(), failIfRun());
            var newerLoad = PlayerLogins.load(persistence, pendingLogin());

            olderQuests.complete();

            assertThat(olderLoad.join()).isFalse();
            assertThat(newerLoad.join()).isTrue();
        }

        @Test
        void load_ShouldNotReconcile_WhenANewerLoginStartsBeforeReconcileRuns() {
            ManualExecutor database = useManualDatabase();
            AtomicInteger reconciles = new AtomicInteger();
            var load = persistence.load(pendingLogin(), reconciles::incrementAndGet);

            pendingLogin();
            database.runNext();

            assertThat(reconciles).hasValue(0);
            assertThat(load.join()).isFalse();
        }

        @Test
        void load_ShouldReturnFalse_WhenTheLoginIsAbandonedWhileReconcileRuns() {
            var login = pendingLogin();
            AtomicBoolean reconciled = new AtomicBoolean();

            var load = persistence.load(login, () -> {
                reconciled.set(true);
                coordinator.abandon(login);
            });

            assertThat(load.join()).isFalse();
            assertThat(reconciled).isTrue();
        }

        @Test
        void load_ShouldFailWithoutMarkingTheLoginFailed_WhenReconcileThrows() {
            var load = persistence.load(pendingLogin(), () -> {
                throw new IllegalStateException("statuses cannot be stored");
            });

            assertThatThrownBy(load::join).isInstanceOf(CompletionException.class);

            assertThat(lifecycle.readiness(player)).isEqualTo(LOADING);
            assertThat(quests.failedLoadNotifications()).isZero();
        }

        @Test
        @Timeout(10)
        void load_ShouldNotBlockANewLogin_WhileReconcileRuns() throws Exception {
            var login = pendingLogin();
            CountDownLatch workStarted = new CountDownLatch(1);
            CountDownLatch finishWork = new CountDownLatch(1);
            ExecutorService workers = Executors.newFixedThreadPool(2);
            try {
                var running = workers.submit(() -> persistence.load(login, () -> {
                    workStarted.countDown();
                    awaitQuietly(finishWork);
                }).join());
                assertThat(workStarted.await(5, TimeUnit.SECONDS)).isTrue();

                var newLogin = workers.submit(this::pendingLoginOnOtherThread);

                assertThat(newLogin.get(1, TimeUnit.SECONDS).generation())
                        .isGreaterThan(login.generation());
                finishWork.countDown();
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
