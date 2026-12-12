package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignLogCacheTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f3");
    private static final CampaignId STORY_CAMPAIGN_ID = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST_CAMPAIGN_ID = CampaignId.of("school_playtest");

    private PlayerDataCache playerDataCache;
    private CampaignLogCache logCache;

    @BeforeEach
    void setUp() {
        playerDataCache = new PlayerDataCache();
        logCache = new CampaignLogCache(playerDataCache);
    }

    @Nested
    class Of {

        @Test
        void registersAnEmptyLogForAnUnknownPlayer() {
            // Act
            CampaignLog log = logCache.of(PLAYER_ID);

            // Assert
            assertThat(logCache.find(PLAYER_ID)).contains(log);
            assertThat(log.statuses().statuses()).isEmpty();
            assertThat(playerDataCache.isDirty(PLAYER_ID)).isFalse();
        }

        @Test
        void returnsTheSameLogEachTime() {
            // Arrange
            CampaignLog first = logCache.of(PLAYER_ID);

            // Act & Assert
            assertThat(logCache.of(PLAYER_ID)).isSameAs(first);
        }
    }

    @Nested
    class Find {

        @Test
        void isEmptyForAnUnknownPlayer() {
            // Act & Assert
            assertThat(logCache.find(PLAYER_ID)).isEmpty();
        }
    }

    @Nested
    class Put {

        @Test
        void replacesTheCachedLogWithoutMarkingPlayerDirty() {
            // Arrange
            logCache.of(PLAYER_ID);
            CampaignLog restored = CampaignLog.restore(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS)), Optional.of(STORY_CAMPAIGN_ID));

            // Act
            logCache.put(restored);

            // Assert
            assertThat(logCache.find(PLAYER_ID)).containsSame(restored);
            assertThat(logCache.snapshotOf(PLAYER_ID).orElseThrow().statuses().statuses())
                    .containsExactlyEntriesOf(Map.of(STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS));
            assertThat(playerDataCache.isDirty(PLAYER_ID))
                    .as("loading persisted campaign data should not mark the player dirty")
                    .isFalse();
        }
    }

    @Nested
    class Changed {

        @Test
        void marksThePlayerDirty() {
            // Arrange
            CampaignLog log = logCache.of(PLAYER_ID);

            // Act
            logCache.changed(log);

            // Assert
            assertThat(playerDataCache.isDirty(PLAYER_ID)).isTrue();
        }
    }

    @Nested
    class SnapshotOf {

        @Test
        void returnsStatusesAndTheTrackedCampaignTakenTogether() {
            // Arrange
            logCache.put(CampaignLog.restore(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                    PLAYTEST_CAMPAIGN_ID, CampaignStatus.COMPLETED)), Optional.of(STORY_CAMPAIGN_ID)));

            // Act
            Optional<CampaignLogSnapshot> snapshot = logCache.snapshotOf(PLAYER_ID);

            // Assert
            assertThat(snapshot).isPresent();
            assertThat(snapshot.get().statuses().statuses()).containsExactlyInAnyOrderEntriesOf(Map.of(
                    STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                    PLAYTEST_CAMPAIGN_ID, CampaignStatus.COMPLETED));
            assertThat(snapshot.get().trackedCampaign()).contains(STORY_CAMPAIGN_ID);
        }

        @Test
        void isEmptyForAnUnknownPlayer() {
            // Act & Assert
            assertThat(logCache.snapshotOf(PLAYER_ID)).isEmpty();
        }
    }

    @Nested
    class Remove {

        @Test
        void removesTheLogOfThePlayer() {
            // Arrange
            logCache.of(PLAYER_ID);

            // Act
            logCache.remove(PLAYER_ID);

            // Assert
            assertThat(logCache.find(PLAYER_ID)).isEmpty();
        }
    }

    @Nested
    class GetAllCached {

        @Test
        void returnsASnapshotForEveryCachedPlayer() {
            // Arrange
            UUID otherPlayer = UUID.fromString("0a0b0c0d-0000-4000-8000-000000000001");
            logCache.of(PLAYER_ID);
            logCache.of(otherPlayer);

            // Act
            var snapshots = logCache.getAllCached();

            // Assert
            assertThat(snapshots).extracting(snapshot -> snapshot.statuses().player())
                    .containsExactlyInAnyOrder(PLAYER_ID, otherPlayer);
        }
    }
}
