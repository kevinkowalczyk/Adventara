package io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Persists campaign statuses and the tracked campaign independently from the
 * other player-data parts. A save writes both in one transaction.
 * Database reads run on the shared database worker; cache application is deferred
 * to the player-data load coordinator.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignPersistenceService implements PlayerDataPart {

    private final CampaignCache campaignCache;
    private final CampaignDao campaignDao;
    private final DatabaseTransactions transactions;

    private final DatabaseWorker worker;

    /** Loads statuses and applies them to the cache once the asynchronous query completes. */
    public CompletableFuture<Void> loadPlayer(UUID player) {
        return prepareLoad(player).thenAccept(PreparedPlayerDataLoad::apply);
    }

    /** Prepares a load whose cache mutation is applied by the player-data coordinator. */
    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return worker.submit(() -> {
            try {
                PlayerCampaignStatuses statuses = campaignDao.getCampaignStatuses(player);
                Optional<CampaignId> trackedCampaignId = campaignDao.getTrackedCampaignId(player);
                return () -> {
                    campaignCache.putAll(statuses);
                    campaignCache.loadTrackedCampaign(player, trackedCampaignId);
                };
            } catch (DataAccessException exception) {
                log.error("Failed to load campaign data for player {}", player, exception);
                throw exception;
            }
        });
    }

    /**
     * Saves the cached campaign statuses and tracked campaign of one player in one transaction, so either
     * both are stored or neither is.
     */
    @Override
    public void savePlayer(UUID player) {
        PlayerCampaignStatuses statuses = campaignCache.getAll(player);
        Optional<CampaignId> trackedCampaignId = campaignCache.getTrackedCampaignId(player);
        try {
            transactions.inTransaction(() -> {
                campaignDao.savePlayer(statuses);
                campaignDao.saveTrackedCampaign(player, trackedCampaignId);
            });
        } catch (DataAccessException exception) {
            log.error("Failed to save campaign data for player {}", player, exception);
            throw exception;
        }
    }

    /** Saves all currently cached campaign data. */
    public void saveAll() {
        worker.call(() -> {
            List<Exception> failures = new ArrayList<>();
            campaignCache.getAllCached().stream().map(PlayerCampaignStatuses::player).forEach(player -> {
                try {
                    savePlayer(player);
                } catch (Exception exception) {
                    log.error("Failed to save campaign data for player {}", player, exception);
                    failures.add(exception);
                }
            });

            if (!failures.isEmpty()) {
                IllegalStateException aggregate =
                        new IllegalStateException("Failed to save campaign data for one or more players");
                failures.forEach(aggregate::addSuppressed);
                throw aggregate;
            }
            return null;
        });
    }

    /** Removes a player's campaign statuses and tracking from the cache after unloading. */
    @Override
    public void unloadPlayer(UUID player) {
        campaignCache.remove(player);
    }
}
