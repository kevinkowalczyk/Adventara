package de.htwsaar.stl.questplugin.campaign.domain.parser;

import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;

import java.io.InputStream;

public interface CampaignParser {

    Campaign parse(InputStream inputStream);

}