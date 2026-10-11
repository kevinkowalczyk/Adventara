package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidance;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceObjective;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidancePresentation;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceState;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignGuidanceStep;
import java.util.List;
import java.util.Objects;

/** Formats shared campaign guidance into platform-free text for player-facing views. */
public final class CampaignGuidancePresenter {

    private static final String HEADING = "Next steps";

    /** Creates a stateless guidance formatter. */
    public CampaignGuidancePresenter() {
    }

    /**
     * Formats a complete guidance result, preserving every actionable step and objective detail.
     *
     * @param guidance immutable guidance result from the campaign read model
     * @return display heading, state text, highlighted action, and all ordered action labels
     * @throws NullPointerException if {@code guidance} is {@code null}
     */
    public CampaignGuidancePresentation present(CampaignGuidance guidance) {
        Objects.requireNonNull(guidance, "guidance");
        List<String> orderedSteps = guidance.steps().stream()
                .map(this::formatStep)
                .toList();
        return new CampaignGuidancePresentation(
                HEADING,
                statusText(guidance.state()),
                orderedSteps.stream().findFirst(),
                orderedSteps
        );
    }

    /** Formats one action without changing configured quest or NPC names. */
    private String formatStep(CampaignGuidanceStep step) {
        String questName = quote(step.questName());
        return switch (step.action()) {
            case CLAIM_REWARD -> "Left click to complete " + questName
                    + " in your Quest Journal and claim its rewards.";
            case TRACK_OBJECTIVES -> formatObjectives(step, questName);
            case ACCEPT_FROM_JOURNAL -> "Accept " + questName + " in your Quest Journal.";
            case UNLOCK_AT_NPC -> "Open the quest menu at " + contactName(step) + " and select "
                    + questName + " to unlock it. Then accept it separately in your Quest Journal.";
            case ACCEPT_AT_NPC -> "Talk to " + contactName(step) + " to accept " + questName + ".";
            case ACCEPT_IN_DIALOGUE -> "Talk to " + contactName(step) + " and accept " + questName
                    + " in dialogue.";
        };
    }

    /** Adds each objective and its current count to the active quest's single step label. */
    private String formatObjectives(CampaignGuidanceStep step, String questName) {
        StringBuilder text = new StringBuilder("Continue ").append(questName).append(":");
        for (CampaignGuidanceObjective objective : step.objectives()) {
            text.append('\n')
                    .append(objective.title())
                    .append(" (")
                    .append(objective.current())
                    .append('/')
                    .append(objective.required())
                    .append(')');
        }
        return text.toString();
    }

    /** Requires the configured contact promised by an NPC or dialogue action. */
    private String contactName(CampaignGuidanceStep step) {
        return step.contact()
                .map(contact -> quote(contact.displayName()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "NPC guidance action requires a contact"
                ));
    }

    /** Delimits configured names while keeping their contents unchanged. */
    private String quote(String value) {
        return "\"" + value + "\"";
    }

    /** Provides a distinct readable message for each guidance result state. */
    private String statusText(CampaignGuidanceState state) {
        return switch (state) {
            case LOADING -> "Loading guidance for your tracked campaign.";
            case FAILED -> "Could not load guidance for your tracked campaign.";
            case UNAVAILABLE -> "Tracked campaign guidance is unavailable.";
            case NO_TRACKED_CAMPAIGN -> "Track an in-progress campaign to get next steps.";
            case AVAILABLE -> "Next steps for your tracked campaign.";
            case NO_STEPS -> "No next steps are available for your tracked campaign right now.";
        };
    }
}
