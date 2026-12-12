package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CampaignLogPersistenceServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f1");
    private static final CampaignId CAMPAIGN_ID = CampaignId.of("main_story");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DatabaseWorker worker = DatabaseWorkers.inline();
    private CampaignLogCache logCache;
    private CampaignDao campaignDao;
    private CampaignLogPersistenceService persistenceService;

    @BeforeEach
    void setUp() {
        logCache = mock(CampaignLogCache.class);
        campaignDao = mock(CampaignDao.class);
        persistenceService = new CampaignLogPersistenceService(
                logCache,
                campaignDao,
                new DatabaseTransactions(database.dsl(), worker),
                worker
        );
    }

    @Nested
    class PrepareLoad {

        @Test
        void onlyAppliesTheRestoredLogWhenRequested() {
            // Arrange
            PlayerCampaignStatuses persistedStatuses = new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    CAMPAIGN_ID, CampaignStatus.IN_PROGRESS));
            when(campaignDao.getCampaignStatuses(PLAYER_ID)).thenReturn(persistedStatuses);
            when(campaignDao.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));

            // Act
            PreparedPlayerDataLoad preparedLoad = persistenceService.prepareLoad(PLAYER_ID).join();

            // Assert
            verify(logCache, never()).put(any());

            // Act
            preparedLoad.apply();

            // Assert
            ArgumentCaptor<CampaignLog> restored = ArgumentCaptor.forClass(CampaignLog.class);
            verify(logCache).put(restored.capture());
            assertThat(restored.getValue().statuses()).isEqualTo(persistedStatuses);
            assertThat(restored.getValue().trackedCampaign()).contains(CAMPAIGN_ID);
        }
    }

    @Nested
    class SavePlayer {

        @Test
        void persistsTheCachedSnapshot() {
            // Arrange
            PlayerCampaignStatuses statuses = new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    CAMPAIGN_ID, CampaignStatus.IN_PROGRESS));
            when(logCache.snapshotOf(PLAYER_ID)).thenReturn(Optional.of(
                    new CampaignLogSnapshot(statuses, Optional.of(CAMPAIGN_ID))));

            // Act
            saveOnDatabaseThread(persistenceService);

            // Assert
            verify(campaignDao).savePlayer(statuses);
            verify(campaignDao).saveTrackedCampaign(PLAYER_ID, Optional.of(CAMPAIGN_ID));
        }

        @Test
        void leavesAnUncachedPlayerUntouched() {
            // Arrange
            when(logCache.snapshotOf(PLAYER_ID)).thenReturn(Optional.empty());

            // Act
            saveOnDatabaseThread(persistenceService);

            // Assert
            verifyNoInteractions(campaignDao);
        }

        @Test
        void propagatesDatabaseFailure() {
            // Arrange
            PlayerCampaignStatuses statuses = new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    CAMPAIGN_ID, CampaignStatus.COMPLETED));
            DataAccessException failure = new DataAccessException("database unavailable");
            when(logCache.snapshotOf(PLAYER_ID)).thenReturn(Optional.of(
                    new CampaignLogSnapshot(statuses, Optional.empty())));
            doThrow(failure).when(campaignDao).savePlayer(statuses);

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread(persistenceService));

            // Assert
            assertThat(thrown)
                    .as("database failures should be visible to the player-data coordinator")
                    .isSameAs(failure);
        }

        @Test
        void propagatesTrackedCampaignDatabaseFailure() {
            // Arrange
            Optional<CampaignId> trackedCampaignId = Optional.of(CAMPAIGN_ID);
            DataAccessException failure = new DataAccessException("database unavailable");
            when(logCache.snapshotOf(PLAYER_ID)).thenReturn(Optional.of(new CampaignLogSnapshot(
                    new PlayerCampaignStatuses(PLAYER_ID, Map.of(CAMPAIGN_ID, CampaignStatus.IN_PROGRESS)),
                    trackedCampaignId)));
            doThrow(failure).when(campaignDao).saveTrackedCampaign(PLAYER_ID, trackedCampaignId);

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread(persistenceService));

            // Assert
            assertThat(thrown)
                    .as("tracking persistence failures should keep player data dirty")
                    .isSameAs(failure);
        }
    }

    @Nested
    class UnloadPlayer {

        @Test
        void removesThePlayerFromCache() {
            // Act
            persistenceService.unloadPlayer(PLAYER_ID);

            // Assert
            verify(logCache).remove(PLAYER_ID);
        }
    }

    @Nested
    class SaveIsAtomic {

        @Test
        void keepsTheStoredStatusesWhenSavingTheTrackedCampaignFails() {
            // Arrange
            TestDaos daos = new TestDaos(database);
            daos.campaigns.insertInitial(PLAYER_ID, Set.of(CAMPAIGN_ID));
            CampaignLogCache realCache = new CampaignLogCache(new PlayerDataCache());
            realCache.put(CampaignLog.restore(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    CAMPAIGN_ID, CampaignStatus.IN_PROGRESS)), Optional.of(CAMPAIGN_ID)));
            CampaignDao failingDao = spy(daos.campaigns);
            DataAccessException failure = new DataAccessException("tracked campaign write failed");
            doThrow(failure).when(failingDao).saveTrackedCampaign(any(), any());
            CampaignLogPersistenceService failing = new CampaignLogPersistenceService(
                    realCache, failingDao, new DatabaseTransactions(database.dsl(), worker), worker);

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread(failing));

            // Assert
            assertThat(thrown)
                    .as("the failure is still reported as it was before the transaction")
                    .isSameAs(failure);
            assertThat(daos.campaigns.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                    .as("the status change is rolled back together with the tracked campaign")
                    .contains(CampaignStatus.LOCKED);
        }
    }

    @Nested
    class SaveAll {

        @Test
        void persistsEveryCachedPlayer() {
            // Arrange
            UUID secondPlayerId = UUID.randomUUID();
            PlayerCampaignStatuses first = new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    CAMPAIGN_ID, CampaignStatus.COMPLETED));
            PlayerCampaignStatuses second = new PlayerCampaignStatuses(secondPlayerId, Map.of(
                    CAMPAIGN_ID, CampaignStatus.IN_PROGRESS));
            when(logCache.getAllCached()).thenReturn(List.of(
                    new CampaignLogSnapshot(first, Optional.empty()),
                    new CampaignLogSnapshot(second, Optional.of(CAMPAIGN_ID))));

            // Act
            persistenceService.saveAll();

            // Assert
            verify(campaignDao).savePlayer(first);
            verify(campaignDao).saveTrackedCampaign(PLAYER_ID, Optional.empty());
            verify(campaignDao).savePlayer(second);
            verify(campaignDao).saveTrackedCampaign(secondPlayerId, Optional.of(CAMPAIGN_ID));
        }

        @Test
        void continuesAndAggregatesFailures() {
            // Arrange
            UUID secondPlayerId = UUID.randomUUID();
            PlayerCampaignStatuses first = new PlayerCampaignStatuses(PLAYER_ID, Map.of());
            PlayerCampaignStatuses second = new PlayerCampaignStatuses(secondPlayerId, Map.of());
            when(logCache.getAllCached()).thenReturn(List.of(
                    new CampaignLogSnapshot(first, Optional.empty()),
                    new CampaignLogSnapshot(second, Optional.empty())));
            DataAccessException firstFailure = new DataAccessException("first player failed");
            DataAccessException secondFailure = new DataAccessException("second player failed");
            doThrow(firstFailure).when(campaignDao).savePlayer(first);
            doThrow(secondFailure).when(campaignDao).savePlayer(second);

            // Act
            Throwable thrown = catchThrowable(persistenceService::saveAll);

            // Assert
            assertThat(thrown)
                    .as("saving all players should report collected failures")
                    .isInstanceOf(IllegalStateException.class);
            assertThat(thrown.getSuppressed())
                    .as("failures for both players should remain available")
                    .containsExactly(firstFailure, secondFailure);
            verify(campaignDao).savePlayer(second);
        }
    }

    /** Saves on the database thread, as the production callers do. */
    private void saveOnDatabaseThread(CampaignLogPersistenceService service) {
        worker.call(() -> {
            service.savePlayer(PLAYER_ID);
            return null;
        });
    }
}
