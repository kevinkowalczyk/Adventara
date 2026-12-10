package io.github.kevinkowalczyk.adventara.campaign.infrastructure.database;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

@ContextConfiguration(classes = DatabaseIntegrationTestConfig.class)
class CampaignDaoTest extends DatabaseIntegrationTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e1");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e2");
    private static final CampaignId STORY_CAMPAIGN_ID = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST_CAMPAIGN_ID = CampaignId.of("school_playtest");
    private static final CampaignId UNKNOWN_CAMPAIGN_ID = CampaignId.of("unknown");

    @Autowired
    private CampaignDao campaignDao;

    @Test
    void insertCampaignStatuses_ShouldCreateLockedStatuses() {
        // Arrange
        List<CampaignId> campaignIds = List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID);

        // Act
        campaignDao.insertInitial(
                PLAYER_ID,
                campaignIds
        );

        // Assert
        assertThat(campaignDao.getCampaignStatuses(PLAYER_ID).statuses())
                .as("initial statuses for a newly persisted player")
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                        PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
                ));
    }

    @Test
    void insertCampaignStatuses_ShouldBeIdempotent() {
        // Arrange
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));
        campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        // Act
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));

        // Assert
        assertThat(campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID))
                .as("existing campaign status after inserting the same campaign again")
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @ParameterizedTest
    @EnumSource(CampaignStatus.class)
    void setCampaignStatus_ShouldPersistEveryStatus(CampaignStatus status) {
        // Arrange
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));

        // Act
        campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, status);

        // Assert
        assertThat(campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID))
                .as("persisted status for %s", status)
                .contains(status);
    }

    @Test
    void getCampaignStatuses_ShouldOnlyReturnRequestedPlayer() {
        // Arrange
        campaignDao.insertInitial(
                PLAYER_ID,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        campaignDao.insertInitial(OTHER_PLAYER_ID, List.of(UNKNOWN_CAMPAIGN_ID));

        // Act
        Map<CampaignId, CampaignStatus> statuses = campaignDao.getCampaignStatuses(PLAYER_ID).statuses();

        // Assert
        assertThat(statuses)
                .as("statuses returned for the requested player")
                .containsOnlyKeys(
                STORY_CAMPAIGN_ID,
                PLAYTEST_CAMPAIGN_ID
        );
    }

    @Test
    void getCampaignIdsWithStatus_ShouldFilterByStatus() {
        // Arrange
        campaignDao.insertInitial(
                PLAYER_ID,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.AVAILABLE);

        // Act
        Collection<CampaignId> lockedCampaignIds = campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.LOCKED);
        Collection<CampaignId> availableCampaignIds = campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.AVAILABLE);

        // Assert
        assertThat(lockedCampaignIds)
                .as("campaigns with locked status")
                .containsExactly(PLAYTEST_CAMPAIGN_ID);
        assertThat(availableCampaignIds)
                .as("campaigns with available status")
                .containsExactly(STORY_CAMPAIGN_ID);
    }

    @Test
    void getMissingCampaignIds_ShouldReturnOnlyUnpersistedCampaigns() {
        // Arrange
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));

        // Act
        Collection<CampaignId> missing = campaignDao.getMissingCampaignIds(
                PLAYER_ID,
                Set.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );

        // Assert
        assertThat(missing)
                .as("campaign IDs without a persisted status")
                .containsExactly(PLAYTEST_CAMPAIGN_ID);
    }

    @Test
    void savePlayer_ShouldUpdateAllPersistedStatuses() {
        // Arrange
        Map<CampaignId, CampaignStatus> expected = Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS
        );
        campaignDao.insertInitial(PLAYER_ID, expected.keySet());

        // Act
        campaignDao.savePlayer(new PlayerCampaignStatuses(PLAYER_ID, expected));

        // Assert
        assertThat(campaignDao.getCampaignStatuses(PLAYER_ID).statuses())
                .as("all statuses persisted by the player save")
                .containsExactlyInAnyOrderEntriesOf(expected);
    }

    @Test
    void readsForUnknownPlayer_ShouldBeEmptyAndNotCreatePlayer() {
        // Arrange

        // Act
        var status = campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID);
        var statuses = campaignDao.getCampaignStatuses(PLAYER_ID).statuses();
        var lockedCampaignIds = campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.LOCKED);
        var missingCampaignIds = campaignDao.getMissingCampaignIds(PLAYER_ID, Set.of(STORY_CAMPAIGN_ID));
        int persistedPlayerCount = dsl.fetchCount(dsl.selectFrom("players"));

        // Assert
        assertThat(status)
                .as("status for an unknown player")
                .isEmpty();
        assertThat(statuses)
                .as("all statuses for an unknown player")
                .isEmpty();
        assertThat(lockedCampaignIds)
                .as("locked campaigns for an unknown player")
                .isEmpty();
        assertThat(missingCampaignIds)
                .as("missing campaign IDs for an unknown player")
                .containsExactly(STORY_CAMPAIGN_ID);
        assertThat(persistedPlayerCount)
                .as("player records created by read-only DAO operations")
                .isZero();
    }

    @Test
    void saveTrackedCampaign_ShouldPersistSelectionIndependentlyFromStatus() {
        // Arrange
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));
        campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        // Act
        campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

        // Assert
        assertThat(campaignDao.getTrackedCampaignId(PLAYER_ID))
                .as("tracked campaign after saving the player's selection")
                .contains(STORY_CAMPAIGN_ID);
        assertThat(campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID))
                .as("campaign status should be independent from tracking")
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @Test
    void saveTrackedCampaign_ShouldReplacePreviousSelection() {
        // Arrange
        campaignDao.insertInitial(
                PLAYER_ID,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

        // Act
        campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(PLAYTEST_CAMPAIGN_ID));

        // Assert
        assertThat(campaignDao.getTrackedCampaignId(PLAYER_ID))
                .as("only the most recently selected campaign should be persisted")
                .contains(PLAYTEST_CAMPAIGN_ID);
        assertThat(dsl.fetchCount(dsl.selectFrom("player_tracked_campaign")))
                .as("one player cannot have two tracked campaign rows")
                .isOne();
    }

    @Test
    void saveTrackedCampaign_ShouldRemoveSelection_WhenTrackingIsCleared() {
        // Arrange
        campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));
        campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

        // Act
        campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.empty());

        // Assert
        assertThat(campaignDao.getTrackedCampaignId(PLAYER_ID))
                .as("persisted tracking after clearing the selection")
                .isEmpty();
    }
}
