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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CampaignPersistenceServiceTest {

    private static final UUID PLAYER = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f1");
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
        Map<String, CampaignStatus> statuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        when(campaignDao.getCampaignStatuses(PLAYER)).thenReturn(statuses);

        PreparedPlayerDataLoad preparedLoad = persistenceService.prepareLoad(PLAYER).join();

        verify(campaignCache, never()).putAll(PLAYER, statuses);
        preparedLoad.apply();
        verify(campaignCache).putAll(PLAYER, statuses);
    }

    @Test
    void savePlayer_ShouldPersistCacheSnapshot() {
        Map<String, CampaignStatus> statuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        when(campaignCache.getAll(PLAYER)).thenReturn(statuses);

        persistenceService.savePlayer(PLAYER);

        verify(campaignDao).savePlayer(PLAYER, statuses);
    }

    @Test
    void savePlayer_ShouldPropagateDatabaseFailure() {
        Map<String, CampaignStatus> statuses = Map.of(
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        DataAccessException failure = new DataAccessException("database unavailable");
        when(campaignCache.getAll(PLAYER)).thenReturn(statuses);
        doThrow(failure).when(campaignDao).savePlayer(PLAYER, statuses);

        assertThatThrownBy(() -> persistenceService.savePlayer(PLAYER)).isSameAs(failure);
    }

    @Test
    void unloadPlayer_ShouldRemovePlayerFromCache() {
        persistenceService.unloadPlayer(PLAYER);

        verify(campaignCache).remove(PLAYER);
    }
}
