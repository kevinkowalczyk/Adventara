package io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence;

import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLog;
import io.github.kevinkowalczyk.adventara.campaign.domain.log.CampaignLogSnapshot;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.SaveAll;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Loads, saves and unloads the campaign log of each player: statuses and the tracked campaign.
 *
 * <p>The log lives in the in-memory cache while the player is active. Loading restores the log from the
 * stored statuses and tracking. Saving takes one snapshot of the log and writes its statuses and tracked
 * campaign in one transaction, so either both are stored or neither is.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignLogPersistenceService implements PlayerDataPart {

    private final CampaignLogCache logCache;
    private final CampaignDao campaignDao;
    private final DatabaseTransactions transactions;

    private final DatabaseWorker worker;

    /** Prepares a load whose cache mutation is applied by the player-data coordinator. */
    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                PlayerCampaignStatuses statuses = campaignDao.getCampaignStatuses(player);
                Optional<CampaignId> trackedCampaignId = campaignDao.getTrackedCampaignId(player);
                CampaignLog restored = CampaignLog.restore(statuses, trackedCampaignId);
                return () -> logCache.put(restored);
            } catch (DataAccessException exception) {
                log.error("Failed to load campaign data for player {}", player, exception);
                throw exception;
            }
        });
    }

    /**
     * Saves the cached campaign log of the given player. A player without a cached log is not touched.
     *
     * @param player the UUID of the player whose campaign log should be saved
     */
    @Override
    public void savePlayer(UUID player) {
        logCache.snapshotOf(player).ifPresent(this::save);
    }

    /** Saves the cached campaign logs of all currently cached players. */
    public void saveAll() {
        SaveAll.onWorker(
                worker,
                logCache::getAllCached,
                snapshot -> snapshot.statuses().player(),
                this::save,
                (player, failure) -> log.error("Failed to save campaign data for player {}", player, failure),
                "Failed to save campaign data for one or more players"
        );
    }

    /**
     * Removes the given player and their campaign log from the in-memory cache.
     *
     * <p>This method does not persist the log before removing it. The caller is therefore responsible
     * for ensuring that any pending changes have been saved beforehand.</p>
     *
     * @param player the UUID of the player to remove from the cache
     */
    @Override
    public void unloadPlayer(UUID player) {
        logCache.remove(player);
    }

    private void save(CampaignLogSnapshot snapshot) {
        UUID player = snapshot.statuses().player();
        try {
            transactions.inTransaction(() -> {
                campaignDao.savePlayer(snapshot.statuses());
                campaignDao.saveTrackedCampaign(player, snapshot.trackedCampaign());
            });
        } catch (DataAccessException exception) {
            log.error("Failed to save campaign data for player {}", player, exception);
            throw exception;
        }
    }
}
