package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Default campaign-status service backed by the campaign cache and database
 * DAO. Campaign definitions themselves are supplied by {@link CampaignRepository}.
 */
@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {

    private final CampaignDao campaignDao;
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
    public Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId) {
        return campaignCache.get(player, campaignId);
    }

    @Override
    public void updateStatus(UUID player, String campaignId, CampaignStatus campaignStatus) {
        campaignCache.put(player, campaignId, campaignStatus);
    }

    @Override
    public Optional<String> getTrackedCampaign(UUID playerId) {
        return campaignCache.getTrackedCampaign(playerId);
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
    public void addMissingCampaigns(UUID player, Collection<Campaign> campaigns) {
        if (campaigns.isEmpty()) {
            return;
        }

        List<String> campaignIds = campaigns.stream()
                .map(Campaign::getId)
                .toList();

        campaignDao.insertCampaignStatuses(player, campaignIds);

        Map<String, CampaignStatus> initialStatuses = campaignIds.stream()
                .collect(Collectors.toUnmodifiableMap(
                        campaignId -> campaignId,
                        ignored -> CampaignStatus.LOCKED
                ));
        campaignCache.putAll(player, initialStatuses);
    }

    @Override
    public Collection<Campaign> findMissingCampaigns(UUID player) {
        Set<String> existingCampaignIds = campaignCache.getAll(player).keySet();
        return campaignRepository.findAll().stream()
                .filter(campaign -> !existingCampaignIds.contains(campaign.getId()))
                .toList();
    }

    @Override
    public Set<String> getPlayableQuestNames(UUID player) {
        Set<String> questNames = new HashSet<>(
                campaignRepository.getStandaloneQuestNames()
        );

        getCampaignsWithStatus(player, CampaignStatus.IN_PROGRESS).stream()
                .map(Campaign::getId)
                .map(campaignRepository::getQuestNames)
                .forEach(questNames::addAll);

        return Set.copyOf(questNames);
    }
}
