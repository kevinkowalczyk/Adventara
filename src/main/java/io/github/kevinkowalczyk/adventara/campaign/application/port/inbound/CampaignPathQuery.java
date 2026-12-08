package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignPath;
import java.util.Optional;
import java.util.UUID;

/** Reads a player's configured quest path for one campaign. */
public interface CampaignPathQuery {

    /** @return the ordered path, or empty when the campaign ID is unknown */
    Optional<CampaignPath> pathOf(UUID player, CampaignId campaignId);
}
