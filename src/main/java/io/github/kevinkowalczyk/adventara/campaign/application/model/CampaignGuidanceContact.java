package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.Objects;
import java.util.Optional;

/** The configured NPC through which a campaign guidance action is available. */
public record CampaignGuidanceContact(
        NpcId npcId,
        String displayName,
        Optional<GuidanceLocation> location
) {

    public CampaignGuidanceContact(NpcId npcId, String displayName) {
        this(npcId, displayName, Optional.empty());
    }

    /**
     * Creates a contact using the NPC identifier and display name chosen by the query service.
     *
     * @param npcId configured NPC identifier
     * @param displayName configured NPC display name, or the NPC identifier when the name is absent
     */
    public CampaignGuidanceContact {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(location, "location");
    }
}
