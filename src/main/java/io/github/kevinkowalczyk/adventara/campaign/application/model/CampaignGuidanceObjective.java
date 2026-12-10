package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import java.util.Objects;
import java.util.Optional;

/** Immutable objective text and progress copied from an active quest. */
public record CampaignGuidanceObjective(
        ObjectiveKey key,
        String title,
        int current,
        int required,
        Optional<GuidanceLocation> area
) {

    public CampaignGuidanceObjective(ObjectiveKey key, String title, int current, int required) {
        this(key, title, current, required, Optional.empty());
    }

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
        Objects.requireNonNull(area, "area");
    }
}
