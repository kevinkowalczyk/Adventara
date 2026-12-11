package io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.ManualExecutor;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterPlayerLifecyclePersistenceTest {
    private final UUID player = UUID.randomUUID();
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final EncounterCache cache = new EncounterCache(dirty);
    private final EncounterDao dao = mock(EncounterDao.class);
    private final ManualExecutor database = new ManualExecutor();
    private final DatabaseWorker worker = DatabaseWorkers.manual(database);
    private final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
    private final QuestStatusPersistenceService statuses = mock(QuestStatusPersistenceService.class);
    private final QuestProgressPersistenceService progress = mock(QuestProgressPersistenceService.class);
    private final SkillPersistenceService skills = mock(SkillPersistenceService.class);
    private final CampaignPersistenceService campaigns = mock(CampaignPersistenceService.class);
    private final PlayerDiscoveryPersistenceService discoveries =
            mock(PlayerDiscoveryPersistenceService.class);
    private final AchievementPersistenceService achievements = mock(AchievementPersistenceService.class);
    private final EncounterPersistenceService encounters =
            new EncounterPersistenceService(cache, dao, worker);
    private final PlayerDataPersistenceService lifecycle = new PlayerDataPersistenceService(
            coordinator, List.of(skills, progress, statuses, campaigns, discoveries, achievements, encounters),
            EncounterTestSupport.noActiveEncounters(), dirty, worker);

    /** Runs the queued database work, including work that the tasks queue themselves. */
    private void runDatabase() {
        database.runAll();
    }

    @BeforeEach
    void setUp() {
        when(statuses.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(progress.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(skills.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(campaigns.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(discoveries.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(achievements.prepareLoad(any())).thenReturn(CompletableFuture.completedFuture(() -> { }));
        when(dao.readPlayerEncounters(player)).thenReturn(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.INCOMPLETE)));
    }

    @Nested
    class Load {

        @Test
        void appliesEncounterStatusesOnlyAfterAsyncReadCompletes() {
            // Act
            var load = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);

            // Assert
            assertThat(load).isNotDone();
            assertThat(cache.getAll(player).statuses()).isEmpty();

            // Act
            runDatabase();

            // Assert
            assertThat(load.join()).isTrue();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
            assertThat(dirty.isDirty(player)).isFalse();
        }

        @Test
        void rejoinDuringReadDiscardsOlderLoginResult() {
            // Arrange
            when(dao.readPlayerEncounters(player)).thenReturn(
                    new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED)),
                    new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED)));
            var oldLoad = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);

            // Act
            var newLoad = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);
            runDatabase();

            // Assert
            assertThat(oldLoad.join()).isFalse();
            assertThat(newLoad.join()).isTrue();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
        }

        @Test
        void failedReadRemainsExceptionalAndDoesNotSaveInventedDefaultsOnLeave() {
            // Arrange
            var failure = new DataAccessException("read failed");
            when(dao.readPlayerEncounters(player)).thenThrow(failure);

            // Act
            var load = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);
            runDatabase();
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThatThrownBy(load::join).isInstanceOf(CompletionException.class).hasCause(failure);
            assertThat(leave).isCompleted();
            assertThat(cache.getAll(player).statuses()).isEmpty();
            verify(dao, never()).savePlayer(any(PlayerEncounterStatuses.class));
            verify(achievements).loadFailed(player);
        }

        @Test
        void otherAreaLoadFailureDoesNotApplyPreparedEncounterDefaults() {
            // Arrange
            when(statuses.prepareLoad(player)).thenReturn(CompletableFuture.failedFuture(
                    new DataAccessException("quest status read failed")));

            // Act
            var load = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);
            runDatabase();
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThatThrownBy(load::join).isInstanceOf(CompletionException.class);
            assertThat(leave).isCompleted();
            assertThat(cache.getAll(player).statuses()).isEmpty();
            verify(dao, never()).savePlayer(any(PlayerEncounterStatuses.class));
        }
    }

    @Nested
    class Leave {

        @Test
        void leaveBeforeLoadCompletesDoesNotRepopulateCache() {
            // Arrange
            var load = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);

            // Act
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThat(load.join()).isFalse();
            assertThat(leave).isCompleted();
            assertThat(cache.getAll(player).statuses()).isEmpty();
            verify(dao, never()).savePlayer(any(PlayerEncounterStatuses.class));
        }

        @Test
        void rejoinDuringLeaveWaitsForSaveAndRetainsNewSessionCache() {
            // Arrange
            PlayerLogins.join(coordinator, player);
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
            var leave = lifecycle.saveAndRemove(player);

            // Act
            var newLoad = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);

            // Assert
            assertThat(database.queuedTasks()).as("only the save is queued, the read waits behind it").isEqualTo(1);

            // Act
            runDatabase();

            // Assert
            assertThat(leave).isCompleted();
            assertThat(newLoad.join()).isTrue();
            verify(dao).savePlayer(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED)));
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
        }

        @Test
        void cleanLeaveUnloadsWithoutDatabaseWriteAndPreservesOtherPlayers() {
            // Arrange
            var load = PlayerLogins.joinAndLoad(coordinator, lifecycle, player);
            runDatabase();
            load.join();
            UUID otherPlayer = UUID.randomUUID();
            cache.putAll(new PlayerEncounterStatuses(otherPlayer, Map.of(EncounterId.of("guard"), EncounterStatus.FAILED)));

            // Act
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThat(leave).isCompleted();
            assertThat(cache.getAll(player).statuses()).isEmpty();
            assertThat(cache.get(otherPlayer, EncounterId.of("guard"))).contains(EncounterStatus.FAILED);
            verify(dao, never()).savePlayer(any(PlayerEncounterStatuses.class));
        }
    }

    @Nested
    class Save {

        @Test
        void failedSaveRetainsDirtyCacheForAutosaveRetry() {
            // Arrange
            PlayerLogins.join(coordinator, player);
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
            doThrow(new DataAccessException("write failed")).doNothing()
                    .when(dao).savePlayer(any(PlayerEncounterStatuses.class));

            // Act
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThatThrownBy(leave::join).isInstanceOf(CompletionException.class);
            assertThat(dirty.isDirty(player)).isTrue();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);

            // Act
            var retry = lifecycle.saveDirtyPlayers();
            runDatabase();

            // Assert
            assertThat(retry).isCompleted();
            assertThat(dirty.isDirty(player)).isFalse();
            assertThat(cache.getAll(player).statuses()).isEmpty();
        }

        @Test
        void changeDuringLeaveSaveRetainsOfflineDataUntilNextSuccessfulSave() {
            // Arrange
            PlayerLogins.join(coordinator, player);
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.FAILED);
            doAnswer(invocation -> {
                cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
                return null;
            }).doNothing().when(dao).savePlayer(any(PlayerEncounterStatuses.class));

            // Act
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();

            // Assert
            assertThat(leave).isCompleted();
            assertThat(dirty.isDirty(player)).isTrue();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
            verify(dao).savePlayer(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.FAILED)));

            // Act
            var retry = lifecycle.save(player);
            runDatabase();

            // Assert
            assertThat(retry.join()).isTrue();
            verify(dao).savePlayer(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.COMPLETED)));
            assertThat(cache.getAll(player).statuses()).isEmpty();
        }

        @Test
        void offlineAutosaveRetainsNewChangesAndAllowsAnotherCleanupRetry() {
            // Arrange
            PlayerLogins.join(coordinator, player);
            cache.put(player, EncounterId.of("rescue"), EncounterStatus.FAILED);
            doThrow(new DataAccessException("write failed"))
                    .doAnswer(invocation -> {
                        cache.put(player, EncounterId.of("rescue"), EncounterStatus.COMPLETED);
                        return null;
                    }).doNothing().when(dao).savePlayer(any(PlayerEncounterStatuses.class));
            var leave = lifecycle.saveAndRemove(player);
            runDatabase();
            assertThatThrownBy(leave::join).isInstanceOf(CompletionException.class);

            // Act
            var firstRetry = lifecycle.save(player);
            runDatabase();

            // Assert
            assertThat(firstRetry.join()).isTrue();
            assertThat(dirty.isDirty(player)).isTrue();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);

            // Act
            var finalRetry = lifecycle.save(player);
            runDatabase();

            // Assert
            assertThat(finalRetry.join()).isTrue();
            assertThat(cache.getAll(player).statuses()).isEmpty();
            assertThat(dirty.isDirty(player)).isFalse();
        }
    }
}
