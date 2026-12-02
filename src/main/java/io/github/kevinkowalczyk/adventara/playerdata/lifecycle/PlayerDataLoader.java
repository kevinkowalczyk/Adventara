package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerJoinedEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

/**
 * Brings a joining player's data into a usable state in three phases.
 *
 * <ol>
 *   <li><b>Load</b> (database executor): read all player-data parts and publish them to the
 *       caches; see {@link PlayerDataPersistenceService#load}.</li>
 *   <li><b>Reconcile</b> (database executor, queued behind the load): create missing quest and
 *       campaign statuses for definitions added since the last login and finish the achievement
 *       load.</li>
 *   <li><b>Unlock</b> (player context): unlock eligible campaigns and quests, mark the login
 *       {@code READY} and publish {@link PlayerLoadedEvent}.</li>
 * </ol>
 *
 * <p>Every phase first checks that its login is still current, so a quick rejoin silently drops
 * the older chain. A failure in phase 2 or 3 marks that login {@code FAILED}.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDataLoader {

    private final DomainEventSubscriptions eventSubscriptions;
    private final DomainEventPublisher eventPublisher;

    private final QuestStatusInitializer questStatusInitializer;
    private final PlatformTaskScheduler taskScheduler;
    private final QuestUnlockUseCase questUnlocks;
    private final CampaignStatusInitializer campaignStatusInitializer;
    private final CampaignUnlockUseCase campaignUnlocks;
    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final PlayerLoadCoordinator loadCoordinator;
    private final AchievementLoadCompletion achievementLoadCompletion;

    @PostConstruct
    public void registerEventHandlers() {
        eventSubscriptions.register(this);
    }

    /** Phase 1: load, then continue only for the login that is still current. */
    @Subscribe
    public void onPlayerJoin(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();
        playerDataPersistenceService.load(player)
                .thenCompose(loadResult -> playerDataPersistenceService.isCurrent(loadResult)
                        ? reconcile(loadResult)
                        : CompletableFuture.completedFuture(null))
                .exceptionally(ex -> {
                    log.error("Could not load player data {}", player, ex);
                    return null;
                });
    }

    /** Phase 2: initialize statuses for new definitions, then hand over to the player context. */
    private CompletableFuture<Void> reconcile(PlayerDataLoadResult loadResult) {
        PlayerLoadCoordinator.Session session = sessionOf(loadResult);
        return playerDataPersistenceService.continueLoad(loadResult, () -> {
            if (!playerDataPersistenceService.isCurrent(loadResult)) {
                return;
            }
            UUID player = loadResult.player();
            questStatusInitializer.initializeMissing(player);
            campaignStatusInitializer.initializeMissing(player);
            playerDataPersistenceService.applyIfCurrent(
                    loadResult, () -> achievementLoadCompletion.completeLoad(player));
            boolean scheduled = taskScheduler.executeForPlayer(player, () -> unlock(session));
            if (!scheduled) {
                loadCoordinator.markFailed(session);
                log.warn("Could not schedule post-load checks for player {}", player);
            }
        }).whenComplete((ignored, failure) -> {
            if (failure != null) {
                loadCoordinator.markFailed(session);
            }
        });
    }

    /** Phase 3 (player context): run unlock checks and announce the completed load. */
    private void unlock(PlayerLoadCoordinator.Session session) {
        UUID player = session.player();
        boolean ready;
        try {
            ready = loadCoordinator.completePostLoad(session, () -> {
                campaignUnlocks.unlockEligibleCampaigns(player);
                questUnlocks.unlockEligible(player);
            });
        } catch (RuntimeException failure) {
            loadCoordinator.markFailed(session);
            log.error("Could not finish post-load checks for player {}", player, failure);
            return;
        }
        if (ready) {
            try {
                eventPublisher.publish(new PlayerLoadedEvent(player, session.generation()));
            } catch (RuntimeException failure) {
                log.warn("Could not announce completed player load for {}", player, failure);
            }
        }
    }

    /** Keeps the load's generation when reporting a delayed success or failure. */
    private static PlayerLoadCoordinator.Session sessionOf(PlayerDataLoadResult loadResult) {
        return new PlayerLoadCoordinator.Session(loadResult.player(), loadResult.generation());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
