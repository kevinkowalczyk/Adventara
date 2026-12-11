package io.github.kevinkowalczyk.adventara.campaign.infrastructure.database;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignDaoTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e1");
    private static final UUID OTHER_PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00e2");
    private static final CampaignId STORY_CAMPAIGN_ID = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST_CAMPAIGN_ID = CampaignId.of("school_playtest");
    private static final CampaignId UNKNOWN_CAMPAIGN_ID = CampaignId.of("unknown");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final CampaignDao campaignDao = new TestDaos(database).campaigns;

    @Nested
    class InsertInitial {

        @Test
        void createsLockedStatusesForNewCampaigns() {
            // Arrange
            List<CampaignId> campaignIds = List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID);

            // Act
            campaignDao.insertInitial(PLAYER_ID, campaignIds);

            // Assert
            assertThat(campaignDao.getCampaignStatuses(PLAYER_ID).statuses())
                    .as("initial statuses for a newly persisted player")
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                            PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
                    ));
        }

        @Test
        void keepsTheExistingStatusWhenTheCampaignIsInsertedAgain() {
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
    }

    @Nested
    class SetCampaignStatus {

        @ParameterizedTest
        @EnumSource(CampaignStatus.class)
        void persistsEveryStatus(CampaignStatus status) {
            // Arrange
            campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID));

            // Act
            campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, status);

            // Assert
            assertThat(campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID))
                    .as("persisted status for %s", status)
                    .contains(status);
        }
    }

    @Nested
    class GetCampaignStatuses {

        @Test
        void returnsOnlyTheRequestedPlayersCampaigns() {
            // Arrange
            campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID));
            campaignDao.insertInitial(OTHER_PLAYER_ID, List.of(UNKNOWN_CAMPAIGN_ID));

            // Act
            Map<CampaignId, CampaignStatus> statuses = campaignDao.getCampaignStatuses(PLAYER_ID).statuses();

            // Assert
            assertThat(statuses)
                    .as("statuses returned for the requested player")
                    .containsOnlyKeys(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID);
        }
    }

    @Nested
    class GetCampaignIdsWithStatus {

        @Test
        void filtersByStatus() {
            // Arrange
            campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID));
            campaignDao.setCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.AVAILABLE);

            // Act
            Collection<CampaignId> lockedCampaignIds =
                    campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.LOCKED);
            Collection<CampaignId> availableCampaignIds =
                    campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.AVAILABLE);

            // Assert
            assertThat(lockedCampaignIds)
                    .as("campaigns with locked status")
                    .containsExactly(PLAYTEST_CAMPAIGN_ID);
            assertThat(availableCampaignIds)
                    .as("campaigns with available status")
                    .containsExactly(STORY_CAMPAIGN_ID);
        }
    }

    @Nested
    class GetMissingCampaignIds {

        @Test
        void returnsOnlyCampaignsWithoutAPersistedStatus() {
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
    }

    @Nested
    class SavePlayer {

        @Test
        void updatesAllPersistedStatuses() {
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
    }

    @Nested
    class ReadsForUnknownPlayer {

        @Test
        void areEmptyAndDoNotCreateThePlayer() {
            // Act
            var status = campaignDao.getCampaignStatus(PLAYER_ID, STORY_CAMPAIGN_ID);
            var statuses = campaignDao.getCampaignStatuses(PLAYER_ID).statuses();
            var lockedCampaignIds = campaignDao.getCampaignIdsWithStatus(PLAYER_ID, CampaignStatus.LOCKED);
            var missingCampaignIds = campaignDao.getMissingCampaignIds(PLAYER_ID, Set.of(STORY_CAMPAIGN_ID));
            int persistedPlayerCount = database.count("players");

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
    }

    @Nested
    class SaveTrackedCampaign {

        @Test
        void persistsTheSelectionIndependentlyFromStatus() {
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
        void replacesThePreviousSelection() {
            // Arrange
            campaignDao.insertInitial(PLAYER_ID, List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID));
            campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

            // Act
            campaignDao.saveTrackedCampaign(PLAYER_ID, Optional.of(PLAYTEST_CAMPAIGN_ID));

            // Assert
            assertThat(campaignDao.getTrackedCampaignId(PLAYER_ID))
                    .as("only the most recently selected campaign should be persisted")
                    .contains(PLAYTEST_CAMPAIGN_ID);
            assertThat(database.count("player_tracked_campaign"))
                    .as("one player cannot have two tracked campaign rows")
                    .isOne();
        }

        @Test
        void removesTheSelectionWhenTrackingIsCleared() {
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
}
