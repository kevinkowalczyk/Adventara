package io.github.kevinkowalczyk.adventara.campaign.application.model;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import java.util.Objects;

/**
 * Display data of a configured campaign for other features' menus.
 *
 * @param campaignId stable campaign identifier
 * @param name configured name, or the identifier when the name is missing
 * @param order zero-based position in the configured campaign list
 * @param questIds the campaign's quests in configured order
 */
public record CampaignSummary(CampaignId campaignId, String name, int order, List<QuestId> questIds) {

    public CampaignSummary {
        Objects.requireNonNull(campaignId, "campaignId");
        Objects.requireNonNull(name, "name");
        questIds = List.copyOf(questIds);
    }

    /** @return the quest's zero-based position in this campaign, or -1 if it does not belong here */
    public int positionOf(QuestId questId) {
        return questIds.indexOf(questId);
    }
}
