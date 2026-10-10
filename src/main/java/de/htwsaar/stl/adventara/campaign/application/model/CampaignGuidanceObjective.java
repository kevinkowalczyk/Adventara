package de.htwsaar.stl.adventara.campaign.application.model;

import java.util.Objects;

/** Immutable objective text and progress copied from an active quest. */
public record CampaignGuidanceObjective(
        String key,
        String title,
        int current,
        int required
) {

    /**
     * Creates an objective snapshot.
     *
     * @param key stable objective identifier
     * @param title configured objective title
     * @param current current cached progress, or zero when no progress is recorded
     * @param required objective amount required for completion
     */
    public CampaignGuidanceObjective {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(title, "title");
    }
}
