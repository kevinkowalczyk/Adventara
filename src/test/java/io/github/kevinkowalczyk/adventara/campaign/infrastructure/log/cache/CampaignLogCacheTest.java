package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CampaignLogCacheTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f3");
    private static final CampaignId STORY_CAMPAIGN_ID = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST_CAMPAIGN_ID = CampaignId.of("school_playtest");

    private PlayerDataCache playerDataCache;
    private CampaignLogCache campaignCache;

    @BeforeEach
    void setUp() {
        playerDataCache = new PlayerDataCache();
        campaignCache = new CampaignLogCache(playerDataCache);
    }

    @Nested
    class PutAll {

        @Test
        void initializesStatusesWithoutMarkingPlayerDirty() {
            // Arrange
            Map<CampaignId, CampaignStatus> loadedStatuses = Map.of(
                    STORY_CAMPAIGN_ID,
                    CampaignStatus.LOCKED
            );

            // Act
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, loadedStatuses));

            // Assert
            assertThat(campaignCache.get(PLAYER_ID, STORY_CAMPAIGN_ID))
                    .as("loaded campaign status should be available in the cache")
                    .contains(CampaignStatus.LOCKED);
            assertThat(playerDataCache.isDirty(PLAYER_ID))
                    .as("loading campaign statuses should not mark a player dirty")
                    .isFalse();
        }

        @Test
        void addsMissingStatusesWithoutOverwritingExistingState() {
            // Arrange
            campaignCache.put(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED);
            long dirtyVersionBeforeLoading = playerDataCache.getDirtyVersion(PLAYER_ID);

            // Act
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                    PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
            )));

            // Assert
            assertThat(campaignCache.getAll(PLAYER_ID).statuses())
                    .as("loaded statuses should only fill campaigns absent from the cache")
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED,
                            PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
                    ));
            assertThat(playerDataCache.getDirtyVersion(PLAYER_ID))
                    .as("filling missing loaded statuses should not create a new dirty version")
                    .isEqualTo(dirtyVersionBeforeLoading);
        }
    }

    @Nested
    class Put {

        @Test
        void marksPlayerDirty() {
            // Arrange
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    STORY_CAMPAIGN_ID,
                    CampaignStatus.LOCKED
            )));

            // Act
            campaignCache.put(PLAYER_ID, STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

            // Assert
            assertThat(campaignCache.get(PLAYER_ID, STORY_CAMPAIGN_ID))
                    .as("a status change should replace the cached campaign status")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(playerDataCache.isDirty(PLAYER_ID))
                    .as("a status change should mark the player dirty")
                    .isTrue();
        }
    }

    @Nested
    class LoadTrackedCampaign {

        @Test
        void restoresTheSelectionWithoutMarkingPlayerDirty() {
            // Act
            campaignCache.loadTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

            // Assert
            assertThat(campaignCache.getTrackedCampaignId(PLAYER_ID))
                    .as("tracked campaign restored from persistence")
                    .contains(STORY_CAMPAIGN_ID);
            assertThat(playerDataCache.isDirty(PLAYER_ID))
                    .as("loading the tracked campaign should not mark player data dirty")
                    .isFalse();
        }
    }

    @Nested
    class SetTrackedCampaign {

        @Test
        void replacesTheSelectionAndMarksPlayerDirty() {
            // Arrange
            campaignCache.loadTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

            // Act
            campaignCache.setTrackedCampaign(PLAYER_ID, PLAYTEST_CAMPAIGN_ID);

            // Assert
            assertThat(campaignCache.getTrackedCampaignId(PLAYER_ID))
                    .as("only the newly selected campaign should remain tracked")
                    .contains(PLAYTEST_CAMPAIGN_ID);
            assertThat(playerDataCache.isDirty(PLAYER_ID))
                    .as("changing the tracked campaign should mark player data dirty")
                    .isTrue();
        }

        @Test
        void doesNotChangeDirtyVersionWhenCampaignIsAlreadyTracked() {
            // Arrange
            campaignCache.setTrackedCampaign(PLAYER_ID, STORY_CAMPAIGN_ID);
            long dirtyVersionBeforeReselection = playerDataCache.getDirtyVersion(PLAYER_ID);

            // Act
            campaignCache.setTrackedCampaign(PLAYER_ID, STORY_CAMPAIGN_ID);

            // Assert
            assertThat(playerDataCache.getDirtyVersion(PLAYER_ID))
                    .as("selecting the already tracked campaign should not change player data")
                    .isEqualTo(dirtyVersionBeforeReselection);
        }
    }

    @Nested
    class Remove {

        @Test
        void removesStatusesAndTrackedCampaign() {
            // Arrange
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS)));
            campaignCache.loadTrackedCampaign(PLAYER_ID, Optional.of(STORY_CAMPAIGN_ID));

            // Act
            campaignCache.remove(PLAYER_ID);

            // Assert
            assertThat(campaignCache.getAll(PLAYER_ID).statuses())
                    .as("campaign statuses after unloading player data")
                    .isEmpty();
            assertThat(campaignCache.getTrackedCampaignId(PLAYER_ID))
                    .as("tracked campaign after unloading player data")
                    .isEmpty();
        }
    }
}
