package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Player-specific, platform-neutral data for a configured campaign. */
public record CampaignOverviewEntry(
        CampaignId campaignId,
        String name,
        CampaignStatus status,
        boolean tracked,
        String description,
        int completedQuestCount,
        int totalQuestCount,
        Optional<String> nextGuidanceStep,
        List<String> unmetRequirements
) {

    public CampaignOverviewEntry {
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(nextGuidanceStep, "nextGuidanceStep");
        Objects.requireNonNull(unmetRequirements, "unmetRequirements");
        unmetRequirements = List.copyOf(unmetRequirements);
        if (completedQuestCount < 0 || totalQuestCount < completedQuestCount) {
            throw new IllegalArgumentException("quest counts must be non-negative and ordered");
        }
    }
}
