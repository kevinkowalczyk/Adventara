package io.github.kevinkowalczyk.adventara.campaign.application.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Platform-free display values for campaign guidance. */
public record CampaignGuidancePresentation(
        String heading,
        String statusText,
        Optional<String> highlightedStep,
        List<String> orderedSteps
) {

    /**
     * Creates an immutable presentation containing every currently derived guidance step.
     *
     * @param heading section heading for the guidance display
     * @param statusText readable message for the guidance result state
     * @param highlightedStep highest-priority step, or empty when no steps are available
     * @param orderedSteps every formatted step in guidance priority order
     */
    public CampaignGuidancePresentation {
        Objects.requireNonNull(heading, "heading");
        Objects.requireNonNull(statusText, "statusText");
        Objects.requireNonNull(highlightedStep, "highlightedStep");
        Objects.requireNonNull(orderedSteps, "orderedSteps");
        orderedSteps = List.copyOf(orderedSteps);
    }
}
