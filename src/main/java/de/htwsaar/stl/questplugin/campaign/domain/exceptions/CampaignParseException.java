package de.htwsaar.stl.questplugin.campaign.domain.exceptions;

public class CampaignParseException extends CampaignException {
    public CampaignParseException(String message) {
        super(message);
    }
    public CampaignParseException(String message, Throwable cause) {
        super(message, cause);
    }
}