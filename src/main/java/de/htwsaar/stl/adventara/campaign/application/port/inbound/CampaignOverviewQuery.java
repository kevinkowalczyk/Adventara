package de.htwsaar.stl.adventara.campaign.application.port.inbound;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignOverviewEntry;
import java.util.List;
import java.util.UUID;

/** Reads the campaign cards available to one player, in configured story order. */
public interface CampaignOverviewQuery {

    List<CampaignOverviewEntry> overviewFor(UUID player);
}
