package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;

import java.io.InputStream;

/** Reads one campaign definition document. */
public interface CampaignParser {

    /**
     * Parses one campaign definition without interpreting its IDs and types.
     *
     * @return the raw definition, or null for an empty document
     * @throws DefinitionParseException if the document is malformed or has an unexpected shape
     */
    CampaignConfig parse(InputStream inputStream);

}
