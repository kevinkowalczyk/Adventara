package io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions;

/** Indicates that a campaign definition could not be parsed from its source. */
public class CampaignParseException extends CampaignException {
    public CampaignParseException(String message) {
        super(message);
    }
    public CampaignParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
