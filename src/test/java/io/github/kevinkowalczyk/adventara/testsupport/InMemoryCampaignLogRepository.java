package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignLogRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Map-backed campaign logs for application tests. {@link #seed} and {@link #seedTracked} set up persisted
 * data without marking the player dirty; {@link #isDirty} reports the players the application changed.
 */
public final class InMemoryCampaignLogRepository implements CampaignLogRepository {

    private final Map<UUID, CampaignLog> logs = new HashMap<>();
    private final Set<UUID> dirtyPlayers = new HashSet<>();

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
        dirtyPlayers.add(log.player());
    }

    /** Sets the status of a campaign as if it had been loaded from persistence. */
    public void seed(UUID player, CampaignId campaignId, CampaignStatus status) {
        CampaignLogSnapshot current = snapshotOf(player);
        Map<CampaignId, CampaignStatus> statuses = new HashMap<>(current.statuses().statuses());
        statuses.put(campaignId, status);
        logs.put(player, CampaignLog.restore(new PlayerCampaignStatuses(player, statuses), current.trackedCampaign()));
    }

    /** Sets the tracked campaign as if it had been loaded from persistence; it must be in progress. */
    public void seedTracked(UUID player, CampaignId campaignId) {
        CampaignLogSnapshot current = snapshotOf(player);
        logs.put(player, CampaignLog.restore(current.statuses(), Optional.of(campaignId)));
    }

    public Optional<CampaignStatus> statusOf(UUID player, CampaignId campaignId) {
        return find(player).flatMap(log -> log.statusOf(campaignId));
    }

    public Optional<CampaignId> trackedCampaignId(UUID player) {
        return find(player).flatMap(CampaignLog::trackedCampaign);
    }

    public PlayerCampaignStatuses statuses(UUID player) {
        return find(player).map(CampaignLog::statuses).orElseGet(() -> PlayerCampaignStatuses.empty(player));
    }

    public boolean isDirty(UUID player) {
        return dirtyPlayers.contains(player);
    }

    private CampaignLogSnapshot snapshotOf(UUID player) {
        return find(player).map(CampaignLog::snapshot).orElseGet(() -> new CampaignLogSnapshot(
                PlayerCampaignStatuses.empty(player), Optional.empty()));
    }
}
