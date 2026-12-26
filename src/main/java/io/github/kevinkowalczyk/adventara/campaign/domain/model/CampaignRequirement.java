package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import java.util.Objects;

/** A requirement that must be fulfilled before a campaign becomes available. */
public record CampaignRequirement(CampaignType type, CampaignId campaign) {

    public CampaignRequirement {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(campaign, "campaign");
    }
}
