package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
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

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.LinkedHashMap;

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
    private CampaignLogCache campaignCache;
    private CampaignDao campaignDao;
    private CampaignLogPersistenceService persistenceService;

    @BeforeEach
    void setUp() {
        campaignCache = mock(CampaignLogCache.class);
        campaignDao = mock(CampaignDao.class);
        persistenceService = new CampaignLogPersistenceService(
                campaignCache,
                campaignDao,
                new DatabaseTransactions(database.dsl(), worker),
                worker
        );
    }

    @Nested
    class PrepareLoad {

        @Test
        void onlyAppliesLoadedStatusesWhenRequested() {
            // Arrange
            Map<CampaignId, CampaignStatus> persistedStatuses = Map.of(
                    CAMPAIGN_ID,
                    CampaignStatus.IN_PROGRESS
            );
            when(campaignDao.getCampaignStatuses(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, persistedStatuses));
            when(campaignDao.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));

            // Act
            PreparedPlayerDataLoad preparedLoad = persistenceService.prepareLoad(PLAYER_ID).join();

            // Assert
            verify(campaignCache, never()).putAll(new PlayerCampaignStatuses(PLAYER_ID, persistedStatuses));
            verify(campaignCache, never()).loadTrackedCampaign(PLAYER_ID, Optional.of(CAMPAIGN_ID));

            // Act
            preparedLoad.apply();

            // Assert
            verify(campaignCache).putAll(new PlayerCampaignStatuses(PLAYER_ID, persistedStatuses));
            verify(campaignCache).loadTrackedCampaign(PLAYER_ID, Optional.of(CAMPAIGN_ID));
        }
    }

    @Nested
    class SavePlayer {

        @Test
        void persistsTheCacheSnapshot() {
            // Arrange
            Map<CampaignId, CampaignStatus> cachedStatuses = Map.of(
                    CAMPAIGN_ID,
                    CampaignStatus.COMPLETED
            );
            when(campaignCache.getAll(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, cachedStatuses));
            when(campaignCache.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));

            // Act
            saveOnDatabaseThread(persistenceService);

            // Assert
            verify(campaignDao).savePlayer(new PlayerCampaignStatuses(PLAYER_ID, cachedStatuses));
            verify(campaignDao).saveTrackedCampaign(PLAYER_ID, Optional.of(CAMPAIGN_ID));
        }

        @Test
        void propagatesDatabaseFailure() {
            // Arrange
            Map<CampaignId, CampaignStatus> cachedStatuses = Map.of(
                    CAMPAIGN_ID,
                    CampaignStatus.COMPLETED
            );
            DataAccessException failure = new DataAccessException("database unavailable");
            when(campaignCache.getAll(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, cachedStatuses));
            doThrow(failure).when(campaignDao).savePlayer(new PlayerCampaignStatuses(PLAYER_ID, cachedStatuses));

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
            when(campaignCache.getAll(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, Map.of()));
            when(campaignCache.getTrackedCampaignId(PLAYER_ID)).thenReturn(trackedCampaignId);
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
            verify(campaignCache).remove(PLAYER_ID);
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
            realCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(CAMPAIGN_ID, CampaignStatus.IN_PROGRESS)));
            realCache.loadTrackedCampaign(PLAYER_ID, Optional.of(CAMPAIGN_ID));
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
            Map<UUID, Map<CampaignId, CampaignStatus>> cached = new LinkedHashMap<>();
            cached.put(PLAYER_ID, Map.of(CAMPAIGN_ID, CampaignStatus.COMPLETED));
            cached.put(secondPlayerId, Map.of(CAMPAIGN_ID, CampaignStatus.IN_PROGRESS));
            when(campaignCache.getAllCached()).thenReturn(cached.entrySet().stream()
                    .map(entry -> new PlayerCampaignStatuses(entry.getKey(), entry.getValue()))
                    .toList());
            when(campaignCache.getAll(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, cached.get(PLAYER_ID)));
            when(campaignCache.getAll(secondPlayerId)).thenReturn(new PlayerCampaignStatuses(secondPlayerId, cached.get(secondPlayerId)));
            when(campaignCache.getTrackedCampaignId(PLAYER_ID)).thenReturn(Optional.empty());
            when(campaignCache.getTrackedCampaignId(secondPlayerId)).thenReturn(Optional.of(CAMPAIGN_ID));

            // Act
            persistenceService.saveAll();

            // Assert
            verify(campaignDao).savePlayer(new PlayerCampaignStatuses(PLAYER_ID, cached.get(PLAYER_ID)));
            verify(campaignDao).saveTrackedCampaign(PLAYER_ID, Optional.empty());
            verify(campaignDao).savePlayer(new PlayerCampaignStatuses(secondPlayerId, cached.get(secondPlayerId)));
            verify(campaignDao).saveTrackedCampaign(secondPlayerId, Optional.of(CAMPAIGN_ID));
        }

        @Test
        void continuesAndAggregatesFailures() {
            // Arrange
            UUID secondPlayerId = UUID.randomUUID();
            Map<UUID, Map<CampaignId, CampaignStatus>> cached = new LinkedHashMap<>();
            cached.put(PLAYER_ID, Map.of());
            cached.put(secondPlayerId, Map.of());
            when(campaignCache.getAllCached()).thenReturn(cached.entrySet().stream()
                    .map(entry -> new PlayerCampaignStatuses(entry.getKey(), entry.getValue()))
                    .toList());
            when(campaignCache.getAll(PLAYER_ID)).thenReturn(new PlayerCampaignStatuses(PLAYER_ID, Map.of()));
            when(campaignCache.getAll(secondPlayerId)).thenReturn(new PlayerCampaignStatuses(secondPlayerId, Map.of()));
            DataAccessException firstFailure = new DataAccessException("first player failed");
            DataAccessException secondFailure = new DataAccessException("second player failed");
            doThrow(firstFailure).when(campaignDao).savePlayer(new PlayerCampaignStatuses(PLAYER_ID, Map.of()));
            doThrow(secondFailure).when(campaignDao).savePlayer(new PlayerCampaignStatuses(secondPlayerId, Map.of()));

            // Act
            Throwable thrown = catchThrowable(persistenceService::saveAll);

            // Assert
            assertThat(thrown)
                    .as("saving all players should report collected failures")
                    .isInstanceOf(IllegalStateException.class);
            assertThat(thrown.getSuppressed())
                    .as("failures for both players should remain available")
                    .containsExactly(firstFailure, secondFailure);
            verify(campaignDao).savePlayer(new PlayerCampaignStatuses(secondPlayerId, Map.of()));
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
