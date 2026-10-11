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
    public Set<String> getPlayableQuestNames(UUID player) {
        Set<String> questNames = new HashSet<>(
                campaignRepository.getStandaloneQuestNames()
        );

        campaignCache.getAll(player).entrySet().stream()
                .filter(entry -> entry.getValue() == CampaignStatus.IN_PROGRESS)
                .map(Map.Entry::getKey)
                .map(campaignRepository::getQuestKeys)
                .forEach(questNames::addAll);

        return Set.copyOf(questNames);
    }
}
