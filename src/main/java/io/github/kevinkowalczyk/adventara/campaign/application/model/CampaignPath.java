package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.List;
import java.util.Objects;

/** Immutable story path for one campaign in the player's quest state. */
public record CampaignPath(
        CampaignId campaignId,
        String name,
        String chapterLabel,
        List<CampaignPathNode> nodes
) {

    public CampaignPath {
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(chapterLabel, "chapterLabel");
        Objects.requireNonNull(nodes, "nodes");
        nodes = List.copyOf(nodes);
    }
}
