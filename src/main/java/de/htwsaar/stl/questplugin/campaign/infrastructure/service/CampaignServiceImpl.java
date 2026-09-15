package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDao;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
}
