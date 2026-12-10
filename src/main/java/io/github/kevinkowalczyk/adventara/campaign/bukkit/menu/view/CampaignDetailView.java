package io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.view;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStateCard;
import io.github.kevinkowalczyk.adventara.campaign.bukkit.menu.card.CampaignGuidanceStepCard;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Immutable story path and guidance snapshot consumed by the campaign detail renderer. */
public record CampaignDetailView(
        Optional<CampaignId> campaignId,
        Optional<String> campaignName,
        Optional<CampaignStatus> campaignStatus,
        boolean tracked,
        List<String> unmetRequirements,
        Optional<CampaignPathView> path,
        List<CampaignGuidanceStepCard> steps,
        Optional<CampaignGuidanceStateCard> stateCard
) {

    public CampaignDetailView {
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(campaignName, "campaignName");
        Objects.requireNonNull(campaignStatus, "campaignStatus");
        Objects.requireNonNull(unmetRequirements, "unmetRequirements");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(steps, "steps");
        Objects.requireNonNull(stateCard, "stateCard");
        unmetRequirements = List.copyOf(unmetRequirements);
        steps = List.copyOf(steps);
    }
}
