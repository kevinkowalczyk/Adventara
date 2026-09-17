package de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDao;
import de.htwsaar.stl.questplugin.playerdata.persistence.PreparedPlayerDataLoad;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jooq.exception.DataAccessException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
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
                Map<String, CampaignStatus> statuses = campaignDao.getCampaignStatuses(player);
                Optional<String> trackedCampaignId = campaignDao.getTrackedCampaign(player);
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
            campaignDao.saveTrackedCampaign(player, campaignCache.getTrackedCampaign(player));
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
