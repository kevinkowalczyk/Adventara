package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Immutable guidance calculated from one player's current login generation. */
public record CampaignGuidance(
        long generation,
        CampaignGuidanceState state,
        Optional<CampaignId> campaignId,
        List<CampaignGuidanceStep> steps
) {

    /**
     * Creates an immutable campaign guidance result.
     *
     * @param generation login generation represented by this result, or zero when unavailable
     * @param state readiness or guidance result state
     * @param campaignId tracked campaign identifier when one was resolved
     * @param steps all derived actions in stable guidance priority order
     */
    public CampaignGuidance {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(steps, "steps");
        steps = List.copyOf(steps);
    }

    /**
     * Returns the highest-priority step when guidance is available.
     *
     * @return the first ordered step, or empty when there are no steps
     */
    public Optional<CampaignGuidanceStep> highlightedStep() {
        return steps.stream().findFirst();
    }
}
