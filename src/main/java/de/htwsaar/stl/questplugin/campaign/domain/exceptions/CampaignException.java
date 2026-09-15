package de.htwsaar.stl.questplugin.campaign.domain.exceptions;

public class CampaignException extends RuntimeException {
    public CampaignException(String message) {
        super(message);
    }

    public CampaignException(String message, Throwable cause) {
        super(message, cause);
    }
}
