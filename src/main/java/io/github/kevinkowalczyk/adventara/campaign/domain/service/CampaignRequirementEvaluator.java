package io.github.kevinkowalczyk.adventara.campaign.domain.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Applies campaign requirements to one snapshot of a player's campaign statuses. Pure and
 * thread-safe; used by the lifecycle to unlock campaigns and by the menu to explain locks.
 */
public final class CampaignRequirementEvaluator {

    private CampaignRequirementEvaluator() {
    }

    /**
     * @param campaign campaign whose requirements are checked
     * @param statuses the player's campaign statuses indexed by campaign identifier
     * @return {@code true} when every requirement is met, including when none is configured
     */
    public static boolean areMet(Campaign campaign, Map<CampaignId, CampaignStatus> statuses) {
        return unmet(campaign, statuses).isEmpty();
    }

    /**
     * @param campaign campaign whose requirements are checked
     * @param statuses the player's campaign statuses indexed by campaign identifier
     * @return immutable requirements that are not met, in configured order
     */
    public static List<CampaignRequirement> unmet(Campaign campaign, Map<CampaignId, CampaignStatus> statuses) {
        Objects.requireNonNull(campaign, "campaign");
        Objects.requireNonNull(statuses, "statuses");
        List<CampaignRequirement> requirements = campaign.getRequirements();

        if (requirements == null) {
            return List.of();
        }

        return requirements.stream()
                .filter(requirement -> !isMet(requirement, statuses))
                .toList();
    }

    private static boolean isMet(CampaignRequirement requirement, Map<CampaignId, CampaignStatus> statuses) {
        return switch (requirement.getType()) {
            case CAMPAIGN_COMPLETED -> statuses.get(requirement.getCampaign()) == CampaignStatus.COMPLETED;
        };
    }
}
