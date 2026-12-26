package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;

import java.io.IOException;
import java.util.List;

/** Loads raw campaign definitions from the configured campaign source. */
public interface CampaignLoader {

    /**
     * Loads the supplied campaign resources without validating them. Empty files and files
     * that cannot be parsed are skipped; I/O failures are reported to the caller.
     */
    List<CampaignConfig> loadAll(List<String> resourceNames) throws IOException;

}
