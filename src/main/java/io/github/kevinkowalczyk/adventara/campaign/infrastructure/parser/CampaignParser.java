package io.github.kevinkowalczyk.adventara.campaign.infrastructure.parser;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;

import java.io.InputStream;

/** Converts one campaign definition document into the domain model. */
public interface CampaignParser {

    /** Parses one campaign definition from the supplied stream. */
    Campaign parse(InputStream inputStream);

}
