package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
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
    private final QuestService questService;
    private final QuestStatusService questStatusService;

    @Override
    public List<CampaignQuestView> getTrackedCampaignQuests(UUID playerId) {
        return campaignService.getTrackedCampaign(playerId)
                .map(campaignRepository::getQuestNames)
                .orElseGet(List::of)
                .stream()
                .map(questName -> new CampaignQuestView(
                        questService.getQuest(questName),
                        questStatusService.getQuestStatus(playerId, questName)
                ))
                .toList();
    }
}
