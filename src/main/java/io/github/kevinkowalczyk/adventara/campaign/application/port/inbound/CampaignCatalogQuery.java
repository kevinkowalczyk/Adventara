package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import java.util.Optional;

/** Reads configured campaign definitions for other features. Synchronous and safe from any thread. */
public interface CampaignCatalogQuery {

    /**
     * @param questId stable quest identifier
     * @return the campaign the quest belongs to, or empty for standalone or unknown quests
     */
    Optional<CampaignSummary> campaignOfQuest(QuestId questId);

    /**
     * @param campaignId stable campaign identifier
     * @return the configured campaign, or empty when it is unknown
     */
    Optional<CampaignSummary> campaign(CampaignId campaignId);
}
