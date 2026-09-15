package de.htwsaar.stl.questplugin.campaign.parser;

import de.htwsaar.stl.questplugin.campaign.model.Campaign;

import java.io.InputStream;

public interface CampaignParser {

    Campaign parse(InputStream inputStream);

}