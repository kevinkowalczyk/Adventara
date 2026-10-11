package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Legacy campaign-status writes backed by the campaign cache. Campaign definitions
 * themselves are supplied by {@link CampaignRepository}.
 */
@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {

    private final CampaignCache campaignCache;
    private final CampaignRepository campaignRepository;

    @Override
    public List<Campaign> getCampaignsWithStatus(UUID player, CampaignStatus status) {
        return campaignCache.getAll(player)
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .map(campaignRepository::findById)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public void updateStatus(UUID player, String campaignId, CampaignStatus campaignStatus) {
        campaignCache.put(player, campaignId, campaignStatus);
    }

    @Override
    public void trackCampaign(UUID playerId, String campaignId) {
        campaignCache.setTrackedCampaign(playerId, campaignId);
    }

    @Override
    public void clearTrackedCampaign(UUID playerId) {
        campaignCache.clearTrackedCampaign(playerId);
    }

    @Override
    public Set<String> getPlayableQuestNames(UUID player) {
        Set<String> questNames = new HashSet<>(
                campaignRepository.getStandaloneQuestNames()
        );

        getCampaignsWithStatus(player, CampaignStatus.IN_PROGRESS).stream()
                .map(Campaign::getId)
                .map(campaignRepository::getQuestKeys)
                .forEach(questNames::addAll);

        return Set.copyOf(questNames);
    }
}
