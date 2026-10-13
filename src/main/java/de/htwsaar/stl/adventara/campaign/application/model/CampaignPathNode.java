package de.htwsaar.stl.adventara.campaign.application.model;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;

/** One quest in its configured campaign order. */
public record CampaignPathNode(String questId, String questName, QuestStatus status) {

    public CampaignPathNode {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(questName, "questName");
        Objects.requireNonNull(status, "status");
    }
}
