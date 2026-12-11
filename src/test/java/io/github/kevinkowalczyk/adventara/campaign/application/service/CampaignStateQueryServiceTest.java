package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignStateStore;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CampaignStateQueryServiceTest {

    private static final CampaignId STORY = CampaignId.of("main_story");
    private static final CampaignId PLAYTEST = CampaignId.of("school_playtest");
    private static final CampaignId SIDE = CampaignId.of("side_story");

    private final UUID player = UUID.randomUUID();
    private final InMemoryCampaignStateStore store = new InMemoryCampaignStateStore();
    private final CampaignStateQueryService query = new CampaignStateQueryService(store);

    @BeforeEach
    void setUp() {
        store.put(player, STORY, CampaignStatus.IN_PROGRESS);
        store.put(player, PLAYTEST, CampaignStatus.COMPLETED);
        store.put(player, SIDE, CampaignStatus.COMPLETED);
        store.setTrackedCampaign(player, STORY);
    }

    @Test
    void getCampaignStatus_ShouldReturnCachedStatusOrEmpty() {
        assertThat(query.getCampaignStatus(player, STORY)).contains(CampaignStatus.IN_PROGRESS);
        assertThat(query.getCampaignStatus(player, CampaignId.of("unknown"))).isEmpty();
        assertThat(query.getCampaignStatus(UUID.randomUUID(), STORY)).isEmpty();
    }

    @Test
    void getTrackedCampaign_ShouldReturnCachedSelection() {
        assertThat(query.getTrackedCampaignId(player)).contains(STORY);
        assertThat(query.getTrackedCampaignId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void getCampaignStatuses_ShouldReturnImmutableSnapshot() {
        assertThat(query.getCampaignStatuses(player).statuses()).containsOnlyKeys(STORY, PLAYTEST, SIDE);
        assertThatThrownBy(() -> query.getCampaignStatuses(player).statuses().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getCampaignIdsWithStatus_ShouldFilterByStatus() {
        assertThat(query.getCampaignIdsWithStatus(player, CampaignStatus.COMPLETED))
                .containsExactlyInAnyOrder(PLAYTEST, SIDE);
        assertThat(query.getCampaignIdsWithStatus(player, CampaignStatus.LOCKED)).isEmpty();
    }
}
