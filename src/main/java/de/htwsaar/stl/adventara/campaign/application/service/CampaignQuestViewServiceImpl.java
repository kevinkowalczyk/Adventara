package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignQuestViewService;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignQuestView;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/** Default read-only projection for displaying quests of the tracked campaign. */
@Service
@RequiredArgsConstructor
public class CampaignQuestViewServiceImpl implements CampaignQuestViewService {

    private final PlayerCampaignStateReader campaignState;
    private final CampaignRepository campaignRepository;
    private final QuestCatalogQuery questCatalog;
    private final QuestStatusQuery questStatuses;

    @Override
    public List<CampaignQuestView> getTrackedCampaignQuests(UUID playerId) {
        return campaignState.getTrackedCampaign(playerId)
                .map(campaignRepository::getQuestKeys)
                .orElseGet(List::of)
                .stream()
                .map(questKey -> new CampaignQuestView(
                        questCatalog.getQuest(questKey).orElse(null),
                        questStatuses.statusOf(playerId, questKey).orElse(null)
                ))
                .toList();
    }
}
