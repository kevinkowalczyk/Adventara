package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;

/** One quest in its configured campaign order. */
public record CampaignPathNode(QuestId questId, String questName, QuestStatus status) {

    public CampaignPathNode {
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(questName, "questName");
        Objects.requireNonNull(status, "status");
    }
}
