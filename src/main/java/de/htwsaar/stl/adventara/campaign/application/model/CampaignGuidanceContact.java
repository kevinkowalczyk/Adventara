package de.htwsaar.stl.adventara.campaign.application.model;

import java.util.Objects;

/** The configured NPC through which a campaign guidance action is available. */
public record CampaignGuidanceContact(String npcId, String displayName) {

    /**
     * Creates a contact using the NPC identifier and display name chosen by the query service.
     *
     * @param npcId configured NPC identifier
     * @param displayName configured NPC display name, or the NPC identifier when the name is absent
     */
    public CampaignGuidanceContact {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(displayName, "displayName");
    }
}
