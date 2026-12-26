package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.validator;

/** One semantic error, identifying the campaign and its YAML field path. */
public record CampaignValidationResult(String campaignId, String field, String message) {

    public CampaignValidationResult {
        if (campaignId == null || campaignId.isBlank()) {
            campaignId = "<unknown>";
        }
    }

    @Override
    public String toString() {
        return "Campaign: " + campaignId + " - " + field + ": " + message;
    }
}
