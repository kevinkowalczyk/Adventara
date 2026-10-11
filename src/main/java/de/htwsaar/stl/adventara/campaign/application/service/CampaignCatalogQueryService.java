package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.model.CampaignSummary;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignCatalogQuery;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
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
    public Optional<CampaignSummary> campaignOfQuest(String questId) {
        return campaigns.findCampaignIdForQuest(questId).flatMap(this::campaign);
    }

    @Override
    public Optional<CampaignSummary> campaign(String campaignId) {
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
                ? campaign.getId() : campaign.getName();
        List<String> quests = campaign.getQuests() == null ? List.of() : campaign.getQuests();
        return new CampaignSummary(campaign.getId(), name, order, quests);
    }
}
