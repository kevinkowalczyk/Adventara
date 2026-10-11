package de.htwsaar.stl.adventara.playerdata.lifecycle;

import de.htwsaar.stl.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.playerdata.persistence.PreparedPlayerDataLoad;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerDataPersistenceServiceImpl implements PlayerDataPersistenceService {

    private final PlayerLoadCoordinator loadCoordinator;

    private final QuestStatusPersistenceService statusPersistenceService;
    private final QuestProgressPersistenceService progressPersistenceService;
    private final SkillPersistenceService skillPersistenceService;
    private final CampaignPersistenceService campaignPersistenceService;
    private final PlayerDiscoveryPersistenceService discoveryPersistenceService;

    private final AchievementPersistenceService achievementPersistenceService;
    private final EncounterPersistenceService encounterPersistenceService;

    private final EncounterSessionTermination encounters;
    private final PlayerDataCache playerDataCache;

    @Qualifier("playerDataExecutor")
    private final Executor dbExecutor;

    @Override
    public CompletableFuture<PlayerDataLoadResult> load(UUID player) {
        PlayerLoadCoordinator.Session session = loadCoordinator.beginSession(player);
        try {
            loadCoordinator.applyIfCurrent(
                    session,
                    () -> achievementPersistenceService.beginLoad(player)
            );
        } catch (RuntimeException failure) {
            loadCoordinator.markFailed(session);
            return CompletableFuture.failedFuture(failure);
        }

        return loadCoordinator.enqueue(player, () -> {
            if (playerDataCache.isDirty(player)) {
                boolean adopted = loadCoordinator.applyLoadedData(session, () -> { });
                return CompletableFuture.completedFuture(
                        new PlayerDataLoadResult(player, session.generation(), adopted)
                );
            }

            CompletableFuture<PreparedPlayerDataLoad> statuses = statusPersistenceService.prepareLoad(player);
            CompletableFuture<PreparedPlayerDataLoad> skills = skillPersistenceService.prepareLoad(player);
            CompletableFuture<PreparedPlayerDataLoad> progress = progressPersistenceService.prepareLoad(player);
            CompletableFuture<PreparedPlayerDataLoad> campaigns = campaignPersistenceService.prepareLoad(player);
            CompletableFuture<PreparedPlayerDataLoad> discovered = discoveryPersistenceService.prepareLoad(player);

            CompletableFuture<PreparedPlayerDataLoad> achievements = achievementPersistenceService.prepareLoad(player);

            CompletableFuture<PreparedPlayerDataLoad> encounters =
                    encounterPersistenceService.prepareLoad(player);

            return CompletableFuture.allOf(
                    statuses, skills, progress, campaigns, discovered, achievements, encounters)
                    .thenApply(ignored -> {
                        boolean applied = loadCoordinator.applyLoadedData(session, () -> {
                            statuses.join().apply();
                            skills.join().apply();
                            progress.join().apply();
                            campaigns.join().apply();
                            discovered.join().apply();
                            achievements.join().apply();
                            encounters.join().apply();
                        });
                        return new PlayerDataLoadResult(player, session.generation(), applied);
                    });
        }).whenComplete((result, failure) -> {
            if (failure != null) {
                loadCoordinator.markFailed(session);
                loadCoordinator.applyIfCurrent(
                        session,
                        () -> achievementPersistenceService.loadFailed(player)
                );
            }
        });
    }

    @Override
    public CompletableFuture<Void> continueLoad(PlayerDataLoadResult loadResult, Runnable action) {
        return loadCoordinator.enqueue(loadResult.player(), () ->
                CompletableFuture.runAsync(() -> {
                    if (isCurrent(loadResult)) {
                        action.run();
                    }
                }, dbExecutor)
        );
    }

    @Override
    public boolean applyIfCurrent(PlayerDataLoadResult loadResult, Runnable action) {
        return loadResult.applied() && loadCoordinator.applyIfCurrent(
                new PlayerLoadCoordinator.Session(loadResult.player(), loadResult.generation()), action);
    }

    @Override
    public boolean isCurrent(PlayerDataLoadResult loadResult) {
        return loadResult.applied()
                && loadCoordinator.isStillCurrent(loadResult.player(), loadResult.generation());
    }

    @Override
    public CompletableFuture<Void> saveDirtyPlayers() {
        List<CompletableFuture<Boolean>> saves = playerDataCache.getDirtyPlayers()
                .stream()
                .map(this::save)
                .toList();
        return CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new));
    }

    @Override
    public CompletableFuture<Boolean> save(UUID player) {
        return loadCoordinator.enqueue(player, () ->
                CompletableFuture.supplyAsync(() -> {
                    boolean saved = saveNow(player);
                    if (saved) {
                        loadCoordinator.applyIfInactive(player,
                                () -> !playerDataCache.isDirty(player), () -> remove(player));
                    }
                    return saved;
                }, dbExecutor)
        );
    }

    /** Persists a versioned snapshot; newer changes keep the player dirty for another save. */
    private boolean saveNow(UUID player) {
        long dirtyVersion = playerDataCache.getDirtyVersion(player);

        try {
            skillPersistenceService.savePlayer(player);
            progressPersistenceService.savePlayer(player);
            statusPersistenceService.savePlayer(player);
            campaignPersistenceService.savePlayer(player);
            discoveryPersistenceService.savePlayer(player);
            achievementPersistenceService.savePlayer(player);
            encounterPersistenceService.savePlayer(player);

            playerDataCache.markClean(player, dirtyVersion);

            return true;
        } catch (Exception ex) {
            log.error("Could not save player data for {}",
                    player,
                    ex
            );

            return false;
        }
    }

    @Override
    public void remove(UUID player) {

        skillPersistenceService.unloadPlayer(player);
        progressPersistenceService.unloadPlayer(player);
        statusPersistenceService.unloadPlayer(player);
        campaignPersistenceService.unloadPlayer(player);
        discoveryPersistenceService.unloadPlayer(player);
        achievementPersistenceService.unloadPlayer(player);
        encounterPersistenceService.unloadPlayer(player);

        playerDataCache.remove(player);
    }

    @Override
    public CompletableFuture<Void> saveAndRemove(UUID player) {
        CompletableFuture<Void> outcomesApplied = new CompletableFuture<>();
        PlayerLoadCoordinator.Session session;
        CompletableFuture<Void> saved;
        // Install the leave barrier before a concurrent rejoin can enqueue its load.
        synchronized (loadCoordinator) {
            session = loadCoordinator.endCurrentSession(player);
            saved = loadCoordinator.enqueue(player, () -> outcomesApplied.thenCompose(ignored ->
                    CompletableFuture.runAsync(() -> saveAndUnload(session), dbExecutor)));
        }
        try {
            encounters.stopForPlayer(player, session.generation()).whenComplete((ignored, failure) -> {
                if (failure == null) {
                    outcomesApplied.complete(null);
                } else {
                    outcomesApplied.completeExceptionally(failure);
                }
            });
        } catch (RuntimeException failure) {
            outcomesApplied.completeExceptionally(failure);
        }
        return saved;
    }

    /** Saves the finished login after result processing and removes only clean offline data. */
    private void saveAndUnload(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        if (playerDataCache.isDirty(player) && !saveNow(player)) {
            throw new CompletionException(
                    new IllegalStateException("Could not save player data for " + player));
        }
        loadCoordinator.applyIfInactive(session,
                () -> !playerDataCache.isDirty(player), () -> remove(player));
    }
}
