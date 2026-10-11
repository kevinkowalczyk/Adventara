package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/** Default read-only projection for displaying quests of the tracked campaign. */
@Service
@RequiredArgsConstructor
public class CampaignQuestViewServiceImpl implements CampaignQuestViewService {

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;
    private final QuestCatalogQuery questCatalog;
    private final QuestStatusService questStatusService;

    @Override
    public List<CampaignQuestView> getTrackedCampaignQuests(UUID playerId) {
        return campaignService.getTrackedCampaign(playerId)
                .map(campaignRepository::getQuestKeys)
                .orElseGet(List::of)
                .stream()
                .map(questKey -> new CampaignQuestView(
                        questCatalog.getQuest(questKey).orElse(null),
                        questStatusService.getQuestStatus(playerId, questKey)
                ))
                .toList();
    }
}
