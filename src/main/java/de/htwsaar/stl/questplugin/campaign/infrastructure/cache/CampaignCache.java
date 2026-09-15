package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface CampaignCache {

    void put(UUID player, String campaignId, CampaignStatus status);

    void putAll(UUID player, Map<String, CampaignStatus> campaignStatusMap);

    Optional<CampaignStatus> get(UUID player, String campaignId);

    Map<String, CampaignStatus> getAll(UUID player);

    Map<String, CampaignStatus> remove(UUID player);

    Map<UUID, Map<String, CampaignStatus>> getAllCached();

    void markDirty(UUID player);

}