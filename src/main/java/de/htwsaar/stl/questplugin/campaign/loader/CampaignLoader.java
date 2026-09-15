package de.htwsaar.stl.questplugin.campaign.loader;


import de.htwsaar.stl.questplugin.campaign.model.Campaign;

import java.io.IOException;
import java.util.List;

public interface CampaignLoader {

    List<Campaign> loadAll(List<String> resourceNames) throws IOException;

}