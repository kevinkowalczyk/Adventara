package de.htwsaar.stl.adventara.campaign.application.port.inbound;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignQuestView;
import java.util.List;
import java.util.UUID;

/** Supplies the read-only quest view of a player's tracked campaign. */
public interface CampaignQuestViewService {

    /** Returns the tracked campaign's quests in definition order with their current statuses. */
    List<CampaignQuestView> getTrackedCampaignQuests(UUID playerId);
}
