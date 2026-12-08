package io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Persists campaign statuses and the tracked campaign independently from the
 * other player-data parts.
 * Database reads run on the campaign executor; cache application is deferred
 * to the player-data load coordinator.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignPersistenceServiceImpl implements CampaignPersistenceService {

    private final CampaignCache campaignCache;
    private final CampaignDao campaignDao;

    @Qualifier("campaignExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<PreparedPlayerDataLoad> prepareLoad(UUID player) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<CampaignId, CampaignStatus> statuses = campaignDao.getCampaignStatuses(player);
                Optional<CampaignId> trackedCampaignId = campaignDao.getTrackedCampaignId(player);
                return () -> {
                    campaignCache.putAll(player, statuses);
                    campaignCache.loadTrackedCampaign(player, trackedCampaignId);
                };
            } catch (DataAccessException exception) {
                log.error("Failed to load campaign data for player {}", player, exception);
                throw exception;
            }
        }, dbExecutor);
    }

    @Override
    public void savePlayer(UUID player) {
        try {
            campaignDao.savePlayer(player, campaignCache.getAll(player));
            campaignDao.saveTrackedCampaign(player, campaignCache.getTrackedCampaignId(player));
        } catch (DataAccessException exception) {
            log.error("Failed to save campaign data for player {}", player, exception);
            throw exception;
        }
    }

    @Override
    public void saveAll() {
        List<Exception> failures = new ArrayList<>();
        campaignCache.getAllCached().keySet().forEach(player -> {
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
    }

    @Override
    public void unloadPlayer(UUID player) {
        campaignCache.remove(player);
    }
}
