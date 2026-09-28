package de.htwsaar.stl.adventara.campaign.infrastructure.parser;

import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;

import java.io.InputStream;

/** Converts one campaign definition document into the domain model. */
public interface CampaignParser {

    /** Parses one campaign definition from the supplied stream. */
    Campaign parse(InputStream inputStream);

}
