package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignCatalogQueryServiceTest {

    private final CampaignCatalogQueryService catalog = new CampaignCatalogQueryService(
            new InMemoryCampaignRepository(List.of(
                    campaign("prologue", "Arrival in Ashwood", List.of("harvest", "firewood")),
                    campaign("alarm", "The Ashwood Alarm", List.of("timber", "defend")),
                    campaign("unnamed", " ", List.of("lonely"))),
                    Set.of(QuestId.of("side_quest"))));

    @Nested
    class CampaignOfQuest {

        @Test
        void returnsTheOwningCampaignWithItsConfiguredOrder() {
            // Act
            CampaignSummary summary = catalog.campaignOfQuest(QuestId.of("defend")).orElseThrow();

            // Assert
            assertThat(summary.campaignId()).isEqualTo(CampaignId.of("alarm"));
            assertThat(summary.name()).isEqualTo("The Ashwood Alarm");
            assertThat(summary.order()).isEqualTo(1);
            assertThat(summary.questIds()).containsExactly(QuestId.of("timber"), QuestId.of("defend"));
            assertThat(summary.positionOf(QuestId.of("defend"))).isEqualTo(1);
        }

        @Test
        void isEmptyForStandaloneAndUnknownQuests() {
            // Act & Assert
            assertThat(catalog.campaignOfQuest(QuestId.of("side_quest"))).isEmpty();
            assertThat(catalog.campaignOfQuest(QuestId.of("missing"))).isEmpty();
        }
    }

    @Nested
    class CampaignById {

        @Test
        void fallsBackToTheIdentifierForBlankNames() {
            // Act
            Optional<CampaignSummary> unnamed = catalog.campaign(CampaignId.of("unnamed"));
            Optional<CampaignSummary> missing = catalog.campaign(CampaignId.of("missing"));

            // Assert
            assertThat(unnamed).get()
                    .extracting(CampaignSummary::name).isEqualTo("unnamed");
            assertThat(missing).isEmpty();
        }
    }

    private static Campaign campaign(String id, String name, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(CampaignId.of(id));
        campaign.setName(name);
        campaign.setQuests(quests.stream().map(QuestId::of).toList());
        return campaign;
    }
}
