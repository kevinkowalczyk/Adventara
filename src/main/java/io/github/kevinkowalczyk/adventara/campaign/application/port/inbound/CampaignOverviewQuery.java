package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignOverviewEntry;
import java.util.List;
import java.util.UUID;

/** Reads the campaign cards available to one player, in configured story order. */
public interface CampaignOverviewQuery {

    List<CampaignOverviewEntry> overviewFor(UUID player);
}
