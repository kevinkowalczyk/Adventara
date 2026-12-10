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
import org.junit.jupiter.api.Test;

class CampaignRequirementEvaluatorTest {

    @Test
    void campaignWithoutRequirements_ShouldAlwaysBeMet() {
        Campaign campaign = campaign();
        campaign.setRequirements(null);

        assertThat(CampaignRequirementEvaluator.areMet(campaign, Map.of())).isTrue();
        campaign.setRequirements(List.of());
        assertThat(CampaignRequirementEvaluator.unmet(campaign, Map.of())).isEmpty();
    }

    @Test
    void completedRequirement_ShouldBeMetOnlyByACompletedCampaign() {
        CampaignRequirement first = completed("first");
        CampaignRequirement second = completed("second");
        Campaign campaign = campaign(first, second);

        var statuses = Map.of(CampaignId.of("first"), CampaignStatus.COMPLETED, CampaignId.of("second"), CampaignStatus.IN_PROGRESS);

        assertThat(CampaignRequirementEvaluator.areMet(campaign, statuses)).isFalse();
        assertThat(CampaignRequirementEvaluator.unmet(campaign, statuses)).containsExactly(second);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "COMPLETED", mode = EnumSource.Mode.EXCLUDE)
    void completedRequirement_ShouldNotBeMetByOtherStatuses(CampaignStatus status) {
        Campaign campaign = campaign(completed("first"));

        assertThat(CampaignRequirementEvaluator.areMet(campaign, Map.of(CampaignId.of("first"), status))).isFalse();
        assertThat(CampaignRequirementEvaluator.areMet(campaign, Map.of())).isFalse();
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
