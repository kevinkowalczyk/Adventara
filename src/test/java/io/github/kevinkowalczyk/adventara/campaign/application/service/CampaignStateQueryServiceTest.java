package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignLogRepository;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignStateQueryServiceTest {

    private static final CampaignId STORY = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST = CampaignId.of("school_playtest");
    private static final CampaignId SIDE = CampaignId.of("side_story");

    private final UUID player = UUID.randomUUID();
    private final InMemoryCampaignLogRepository store = new InMemoryCampaignLogRepository();
    private final CampaignStateQueryService query = new CampaignStateQueryService(store);

    @BeforeEach
    void setUp() {
        store.seed(player, STORY, CampaignStatus.IN_PROGRESS);
        store.seed(player, PLAYTEST, CampaignStatus.COMPLETED);
        store.seed(player, SIDE, CampaignStatus.COMPLETED);
        store.seedTracked(player, STORY);
    }

    @Nested
    class GetCampaignStatus {

        @Test
        void returnsTheCachedStatusOrEmpty() {
            // Act
            Optional<CampaignStatus> story = query.getCampaignStatus(player, STORY);
            Optional<CampaignStatus> unknown = query.getCampaignStatus(player, CampaignId.of("unknown"));
            Optional<CampaignStatus> otherPlayer = query.getCampaignStatus(UUID.randomUUID(), STORY);

            // Assert
            assertThat(story).contains(CampaignStatus.IN_PROGRESS);
            assertThat(unknown).isEmpty();
            assertThat(otherPlayer).isEmpty();
        }
    }

    @Nested
    class GetTrackedCampaignId {

        @Test
        void returnsTheCachedSelection() {
            // Act
            Optional<CampaignId> tracked = query.getTrackedCampaignId(player);
            Optional<CampaignId> otherPlayer = query.getTrackedCampaignId(UUID.randomUUID());

            // Assert
            assertThat(tracked).contains(STORY);
            assertThat(otherPlayer).isEmpty();
        }
    }

    @Nested
    class GetCampaignStatuses {

        @Test
        void returnsAnImmutableSnapshot() {
            // Act
            Map<CampaignId, CampaignStatus> statuses = query.getCampaignStatuses(player).statuses();

            // Assert
            assertThat(statuses).containsOnlyKeys(STORY, PLAYTEST, SIDE);
            assertThatThrownBy(() -> query.getCampaignStatuses(player).statuses().clear())
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class GetCampaignIdsWithStatus {

        @Test
        void filtersByStatus() {
            // Act
            Collection<CampaignId> completed = query.getCampaignIdsWithStatus(player, CampaignStatus.COMPLETED);
            Collection<CampaignId> locked = query.getCampaignIdsWithStatus(player, CampaignStatus.LOCKED);

            // Assert
            assertThat(completed).containsExactlyInAnyOrder(PLAYTEST, SIDE);
            assertThat(locked).isEmpty();
        }
    }
}
