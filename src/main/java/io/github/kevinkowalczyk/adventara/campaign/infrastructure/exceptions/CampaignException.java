package io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions;

/** Base exception for invalid or unavailable campaign definitions. */
public class CampaignException extends RuntimeException {
    public CampaignException(String message) {
        super(message);
    }

    public CampaignException(String message, Throwable cause) {
        super(message, cause);
    }
}
