package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCacheImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CampaignCacheTest {

    private static final UUID PLAYER = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f3");
    private static final String STORY_CAMPAIGN_ID = "main_story";
    private static final String PLAYTEST_CAMPAIGN_ID = "school_playtest";

    private PlayerDataCache playerDataCache;
    private CampaignCache campaignCache;

    @BeforeEach
    void setUp() {
        playerDataCache = new PlayerDataCacheImpl();
        campaignCache = new CampaignCacheImpl(playerDataCache);
    }

    @Test
    void putAll_ShouldInitializeStatusesWithoutMarkingPlayerDirty() {
        campaignCache.putAll(PLAYER, Map.of(
                STORY_CAMPAIGN_ID,
                CampaignStatus.LOCKED
        ));

        assertThat(campaignCache.get(PLAYER, STORY_CAMPAIGN_ID)).contains(CampaignStatus.LOCKED);
        assertThat(playerDataCache.isDirty(PLAYER)).isFalse();
    }

    @Test
    void put_ShouldMarkPlayerDirty() {
        campaignCache.putAll(PLAYER, Map.of(
                STORY_CAMPAIGN_ID,
                CampaignStatus.LOCKED
        ));

        campaignCache.put(PLAYER, STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        assertThat(campaignCache.get(PLAYER, STORY_CAMPAIGN_ID))
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(playerDataCache.isDirty(PLAYER)).isTrue();
    }

    @Test
    void putAll_ShouldAddMissingStatusesWithoutOverwritingExistingState() {
        campaignCache.put(PLAYER, STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED);
        long dirtyVersion = playerDataCache.getDirtyVersion(PLAYER);

        campaignCache.putAll(PLAYER, Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));

        assertThat(campaignCache.getAll(PLAYER)).containsExactlyInAnyOrderEntriesOf(Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.COMPLETED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
        assertThat(playerDataCache.getDirtyVersion(PLAYER)).isEqualTo(dirtyVersion);
    }
}
