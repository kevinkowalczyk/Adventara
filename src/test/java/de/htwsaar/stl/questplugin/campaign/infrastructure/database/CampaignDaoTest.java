package de.htwsaar.stl.questplugin.campaign.infrastructure.database;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.questplugin.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class CampaignDaoTest extends DatabaseIntegrationTest {

    private static final UUID PLAYER = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e1");
    private static final UUID OTHER_PLAYER = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e2");
    private static final String STORY_CAMPAIGN_ID = "main_story";
    private static final String PLAYTEST_CAMPAIGN_ID = "school_playtest";
    private static final String UNKNOWN_CAMPAIGN_ID = "unknown";

    @Autowired
    private CampaignDao campaignDao;

    @Test
    void insertCampaignStatuses_ShouldCreateLockedStatuses() {
        campaignDao.insertCampaignStatuses(
                PLAYER,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );

        assertThat(campaignDao.getCampaignStatuses(PLAYER)).containsExactlyInAnyOrderEntriesOf(Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
    }

    @Test
    void insertCampaignStatuses_ShouldBeIdempotent() {
        campaignDao.insertCampaignStatuses(PLAYER, List.of(STORY_CAMPAIGN_ID));
        campaignDao.setCampaignStatus(PLAYER, STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        campaignDao.insertCampaignStatuses(PLAYER, List.of(STORY_CAMPAIGN_ID));

        assertThat(campaignDao.getCampaignStatus(PLAYER, STORY_CAMPAIGN_ID))
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @ParameterizedTest
    @EnumSource(CampaignStatus.class)
    void setCampaignStatus_ShouldPersistEveryStatus(CampaignStatus status) {
        campaignDao.insertCampaignStatuses(PLAYER, List.of(STORY_CAMPAIGN_ID));

        campaignDao.setCampaignStatus(PLAYER, STORY_CAMPAIGN_ID, status);

        assertThat(campaignDao.getCampaignStatus(PLAYER, STORY_CAMPAIGN_ID)).contains(status);
    }

    @Test
    void getCampaignStatuses_ShouldOnlyReturnRequestedPlayer() {
        campaignDao.insertCampaignStatuses(
                PLAYER,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        campaignDao.insertCampaignStatuses(OTHER_PLAYER, List.of(UNKNOWN_CAMPAIGN_ID));

        assertThat(campaignDao.getCampaignStatuses(PLAYER)).containsOnlyKeys(
                STORY_CAMPAIGN_ID,
                PLAYTEST_CAMPAIGN_ID
        );
    }

    @Test
    void getCampaignsWithStatus_ShouldFilterByStatus() {
        campaignDao.insertCampaignStatuses(
                PLAYER,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        campaignDao.setCampaignStatus(PLAYER, STORY_CAMPAIGN_ID, CampaignStatus.AVAILABLE);

        assertThat(campaignDao.getCampaignsWithStatus(PLAYER, CampaignStatus.LOCKED))
                .containsExactly(PLAYTEST_CAMPAIGN_ID);
        assertThat(campaignDao.getCampaignsWithStatus(PLAYER, CampaignStatus.AVAILABLE))
                .containsExactly(STORY_CAMPAIGN_ID);
    }

    @Test
    void getMissingCampaignIds_ShouldReturnOnlyUnpersistedCampaigns() {
        campaignDao.insertCampaignStatuses(PLAYER, List.of(STORY_CAMPAIGN_ID));

        Set<String> missing = campaignDao.getMissingCampaignIds(
                PLAYER,
                Set.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );

        assertThat(missing).containsExactly(PLAYTEST_CAMPAIGN_ID);
    }

    @Test
    void savePlayer_ShouldUpdateAllPersistedStatuses() {
        Map<String, CampaignStatus> expected = Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS
        );
        campaignDao.insertCampaignStatuses(PLAYER, expected.keySet());

        campaignDao.savePlayer(PLAYER, expected);

        assertThat(campaignDao.getCampaignStatuses(PLAYER))
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    @Test
    void readsForUnknownPlayer_ShouldBeEmptyAndNotCreatePlayer() {
        assertThat(campaignDao.getCampaignStatus(PLAYER, STORY_CAMPAIGN_ID)).isEmpty();
        assertThat(campaignDao.getCampaignStatuses(PLAYER)).isEmpty();
        assertThat(campaignDao.getCampaignsWithStatus(PLAYER, CampaignStatus.LOCKED)).isEmpty();
        assertThat(campaignDao.getMissingCampaignIds(PLAYER, Set.of(STORY_CAMPAIGN_ID)))
                .containsExactly(STORY_CAMPAIGN_ID);
        assertThat(dsl.fetchCount(dsl.selectFrom("players"))).isZero();
    }
}
