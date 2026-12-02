package io.github.kevinkowalczyk.adventara.campaign.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CampaignCatalogQueryServiceTest {

    private final CampaignCatalogQueryService catalog = new CampaignCatalogQueryService(
            new InMemoryCampaignRepository(List.of(
                    campaign("prologue", "Arrival in Ashwood", List.of("harvest", "firewood")),
                    campaign("alarm", "The Ashwood Alarm", List.of("timber", "defend")),
                    campaign("unnamed", " ", List.of("lonely"))),
                    Set.of("side_quest")));

    @Test
    void campaignOfQuest_ShouldReturnTheOwningCampaignWithItsConfiguredOrder() {
        CampaignSummary summary = catalog.campaignOfQuest("defend").orElseThrow();

        assertThat(summary.campaignId()).isEqualTo("alarm");
        assertThat(summary.name()).isEqualTo("The Ashwood Alarm");
        assertThat(summary.order()).isEqualTo(1);
        assertThat(summary.questIds()).containsExactly("timber", "defend");
        assertThat(summary.positionOf("defend")).isEqualTo(1);
    }

    @Test
    void campaignOfQuest_ShouldBeEmptyForStandaloneAndUnknownQuests() {
        assertThat(catalog.campaignOfQuest("side_quest")).isEmpty();
        assertThat(catalog.campaignOfQuest("missing")).isEmpty();
    }

    @Test
    void campaign_ShouldFallBackToTheIdentifierForBlankNames() {
        assertThat(catalog.campaign("unnamed")).get()
                .extracting(CampaignSummary::name).isEqualTo("unnamed");
        assertThat(catalog.campaign("missing")).isEmpty();
    }

    private static Campaign campaign(String id, String name, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setName(name);
        campaign.setQuests(quests);
        return campaign;
    }
}
