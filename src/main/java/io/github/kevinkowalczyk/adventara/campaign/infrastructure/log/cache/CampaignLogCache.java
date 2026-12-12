package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache;

import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignLogRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Holds one live {@link CampaignLog} per loaded player, plus the bulk operations used by load, save and unload. */
@Component
@RequiredArgsConstructor
public final class CampaignLogCache implements CampaignLogRepository {

    private final Map<UUID, CampaignLog> logs = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public CampaignLog of(UUID player) {
        return logs.computeIfAbsent(player, CampaignLog::empty);
    }

    @Override
    public Optional<CampaignLog> find(UUID player) {
        return Optional.ofNullable(logs.get(player));
    }

    @Override
    public void changed(CampaignLog log) {
        playerDataCache.markDirty(log.player());
    }

    /** Replaces the cached log of the restored log's player. Loading persisted data does not mark the player dirty. */
    public void put(CampaignLog restored) {
        logs.put(restored.player(), restored);
    }

    /** @return statuses and tracked campaign of the cached player taken together, empty when none are cached */
    public Optional<CampaignLogSnapshot> snapshotOf(UUID player) {
        return find(player).map(CampaignLog::snapshot);
    }

    public void remove(UUID player) {
        logs.remove(player);
    }

    public List<CampaignLogSnapshot> getAllCached() {
        return logs.values().stream()
                .map(CampaignLog::snapshot)
                .toList();
    }
}
