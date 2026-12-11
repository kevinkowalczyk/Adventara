package io.github.kevinkowalczyk.adventara.campaign.domain.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class CampaignRequirementEvaluatorTest {

    @Nested
    class WithoutRequirements {

        @Test
        void isAlwaysMet() {
            // Arrange
            Campaign campaign = campaign();
            campaign.setRequirements(null);

            // Act
            boolean metWithNullRequirements = CampaignRequirementEvaluator.areMet(campaign, Map.of());
            campaign.setRequirements(List.of());

            // Assert
            assertThat(metWithNullRequirements).isTrue();
            assertThat(CampaignRequirementEvaluator.unmet(campaign, Map.of())).isEmpty();
        }
    }

    @Nested
    class CompletedRequirement {

        @Test
        void isMetOnlyByACompletedCampaign() {
            // Arrange
            CampaignRequirement first = completed("first");
            CampaignRequirement second = completed("second");
            Campaign campaign = campaign(first, second);
            var statuses = Map.of(CampaignId.of("first"), CampaignStatus.COMPLETED, CampaignId.of("second"), CampaignStatus.IN_PROGRESS);

            // Act
            boolean met = CampaignRequirementEvaluator.areMet(campaign, statuses);

            // Assert
            assertThat(met).isFalse();
            assertThat(CampaignRequirementEvaluator.unmet(campaign, statuses)).containsExactly(second);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
        void isNotMetByOtherStatuses(CampaignStatus status) {
            // Arrange
            Campaign campaign = campaign(completed("first"));

            // Act
            boolean metByStatus = CampaignRequirementEvaluator.areMet(campaign, Map.of(CampaignId.of("first"), status));
            boolean metWithoutStatus = CampaignRequirementEvaluator.areMet(campaign, Map.of());

            // Assert
            assertThat(metByStatus).isFalse();
            assertThat(metWithoutStatus).isFalse();
        }
    }

    private static Campaign campaign(CampaignRequirement... requirements) {
        Campaign campaign = new Campaign();
        campaign.setId(CampaignId.of("next"));
        campaign.setRequirements(List.of(requirements));
        return campaign;
    }

    private static CampaignRequirement completed(String campaignId) {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(CampaignId.of(campaignId));
        return requirement;
    }
}
