package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator;

/**
 * One semantic error, identifying the campaign and its YAML field path.
 *
 * @param file definition file of the campaign, or null if unknown
 */
public record CampaignValidationResult(String campaignId, String field, String message, String file) {

    public CampaignValidationResult {
        if (campaignId == null || campaignId.isBlank()) {
            campaignId = "<unknown>";
        }
    }

    @Override
    public String toString() {
        return "Campaign: " + campaignId + (file == null ? "" : " (" + file + ")") + " - " + field + ": " + message;
    }
}
