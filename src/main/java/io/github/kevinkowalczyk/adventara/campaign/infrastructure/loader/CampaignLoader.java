package io.github.kevinkowalczyk.adventara.campaign.infrastructure.loader;


import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;

import java.io.IOException;
import java.util.List;

/** Loads campaign definitions from the configured campaign source. */
public interface CampaignLoader {

    /**
     * Loads the supplied campaign resources. Invalid campaign files may be
     * skipped by an implementation; I/O failures are reported to the caller.
     */
    List<Campaign> loadAll(List<String> resourceNames) throws IOException;

}
