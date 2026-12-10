package io.github.kevinkowalczyk.adventara.campaign.domain;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Provides the immutable campaign definitions configured for the plugin.
 * Player-specific statuses are deliberately kept outside this repository.
 */
public interface CampaignRepository {

    /** Returns every configured campaign definition. */
    List<Campaign> findAll();

    /** Finds a campaign definition by its configured identifier. */
    Optional<Campaign> findById(CampaignId campaignId);

    /** Returns the quest ids assigned to a campaign in configured order, or an empty list if it is unknown. */
    List<QuestId> getQuestIds(CampaignId campaignId);

    /** Returns the campaign that owns a quest, if the quest is not standalone. */
    Optional<CampaignId> findCampaignIdForQuest(QuestId questId);

    /** Returns quests that do not belong to any campaign. */
    Collection<QuestId> getStandaloneQuestIds();
}
