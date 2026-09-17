package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.quest.service.PlayerQuestScopeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Campaign-backed implementation of the player-facing quest scopes. */
@Service
@RequiredArgsConstructor
public class PlayerQuestScopeServiceImpl implements PlayerQuestScopeService {

    private final CampaignService campaignService;
    private final CampaignRepository campaignRepository;

    @Override
    public Set<String> getCurrentQuestNames(UUID playerId) {
        Set<String> questNames = new LinkedHashSet<>(getStandaloneQuestNames());
        questNames.addAll(getTrackedCampaignQuestNames(playerId));
        return Set.copyOf(questNames);
    }

    @Override
    public Set<String> getTrackedCampaignQuestNames(UUID playerId) {
        return campaignService.getTrackedCampaign(playerId)
                .map(campaignRepository::getQuestNames)
                .map(Set::copyOf)
                .orElseGet(Set::of);
    }

    @Override
    public Set<String> getAllActiveQuestNames(UUID playerId) {
        return campaignService.getPlayableQuestNames(playerId);
    }

    @Override
    public Set<String> getStandaloneQuestNames() {
        return campaignRepository.getStandaloneQuestNames();
    }
}
