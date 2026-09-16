package de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDao;
import de.htwsaar.stl.questplugin.playerdata.persistence.PreparedPlayerDataLoad;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CampaignPersistenceServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f1");
    private static final String CAMPAIGN_ID = "main_story";

    private CampaignCache campaignCache;
    private CampaignDao campaignDao;
    private CampaignPersistenceService persistenceService;

    @BeforeEach
    void setUp() {
        campaignCache = mock(CampaignCache.class);
        campaignDao = mock(CampaignDao.class);
        persistenceService = new CampaignPersistenceServiceImpl(
                campaignCache,
                campaignDao,
                Runnable::run
        );
    }

    @Test
    void prepareLoad_ShouldOnlyApplyLoadedStatusesWhenRequested() {
        // Arrange
        Map<String, CampaignStatus> persistedStatuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        when(campaignDao.getCampaignStatuses(PLAYER_ID)).thenReturn(persistedStatuses);

        // Act
        PreparedPlayerDataLoad preparedLoad = persistenceService.prepareLoad(PLAYER_ID).join();

        // Assert
        verify(campaignCache, never()).putAll(PLAYER_ID, persistedStatuses);

        // Act
        preparedLoad.apply();

        // Assert
        verify(campaignCache).putAll(PLAYER_ID, persistedStatuses);
    }

    @Test
    void savePlayer_ShouldPersistCacheSnapshot() {
        // Arrange
        Map<String, CampaignStatus> cachedStatuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        when(campaignCache.getAll(PLAYER_ID)).thenReturn(cachedStatuses);

        // Act
        persistenceService.savePlayer(PLAYER_ID);

        // Assert
        verify(campaignDao).savePlayer(PLAYER_ID, cachedStatuses);
    }

    @Test
    void savePlayer_ShouldPropagateDatabaseFailure() {
        // Arrange
        Map<String, CampaignStatus> cachedStatuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        DataAccessException failure = new DataAccessException("database unavailable");
        when(campaignCache.getAll(PLAYER_ID)).thenReturn(cachedStatuses);
        doThrow(failure).when(campaignDao).savePlayer(PLAYER_ID, cachedStatuses);

        // Act
        Throwable thrown = catchThrowable(() -> persistenceService.savePlayer(PLAYER_ID));

        // Assert
        assertThat(thrown)
                .as("database failures should be visible to the player-data coordinator")
                .isSameAs(failure);
    }

    @Test
    void unloadPlayer_ShouldRemovePlayerFromCache() {
        // Act
        persistenceService.unloadPlayer(PLAYER_ID);

        // Assert
        verify(campaignCache).remove(PLAYER_ID);
    }
}
