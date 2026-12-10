package io.github.kevinkowalczyk.adventara.campaign.application.service;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.CampaignSummary;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Summarizes configured campaigns from the definition repository. */
@Service
@RequiredArgsConstructor
public class CampaignCatalogQueryService implements CampaignCatalogQuery {

    private final CampaignRepository campaigns;

    @Override
    public Optional<CampaignSummary> campaignOfQuest(QuestId questId) {
        return campaigns.findCampaignIdForQuest(questId).flatMap(this::campaign);
    }

    @Override
    public Optional<CampaignSummary> campaign(CampaignId campaignId) {
        List<Campaign> all = campaigns.findAll();
        for (int order = 0; order < all.size(); order++) {
            Campaign campaign = all.get(order);
            if (campaign.getId().equals(campaignId)) {
                return Optional.of(summary(campaign, order));
            }
        }
        return Optional.empty();
    }

    private static CampaignSummary summary(Campaign campaign, int order) {
        String name = campaign.getName() == null || campaign.getName().isBlank()
                ? campaign.getId().value() : campaign.getName();
        List<QuestId> quests = campaign.getQuests() == null ? List.of() : campaign.getQuests();
        return new CampaignSummary(campaign.getId(), name, order, quests);
    }
}
