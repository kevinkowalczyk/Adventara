package de.htwsaar.stl.adventara.playerdata.lifecycle;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLoadedEvent;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusInitializer;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.greenrobot.eventbus.Subscribe;
import org.springframework.stereotype.Component;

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

    @Subscribe
    public void onPlayerJoin(PlayerJoinedEvent event) {
        UUID player = event.getPlayer();

        playerDataPersistenceService.load(player)
                .thenCompose(loadResult -> {
                    if (!playerDataPersistenceService.isCurrent(loadResult)) {
                        return CompletableFuture.completedFuture(null);
                    }

                    return continuePlayerLoad(loadResult);
                }).exceptionally(ex -> {
                    log.error("Could not load player data {}",
                            player,
                            ex
                    );
                    return null;
                });
    }

    /** Reconciles new definitions and schedules post-load checks for the originating login. */
    private CompletableFuture<Void> continuePlayerLoad(PlayerDataLoadResult loadResult) {
        return playerDataPersistenceService.continueLoad(loadResult, () -> {
            if (!playerDataPersistenceService.isCurrent(loadResult)) {
                return;
            }

            UUID player = loadResult.player();
            questStatusInitializer.initializeMissing(player);

            campaignStatusInitializer.initializeMissing(player);

            playerDataPersistenceService.applyIfCurrent(
                    loadResult, () -> achievementLoadCompletion.completeLoad(player));

            PlayerLoadCoordinator.Session session = sessionFor(loadResult);
            boolean accepted = taskScheduler.executeForPlayer(player, () ->
                    finishPlayerLoad(loadResult, session));
            if (!accepted) {
                loadCoordinator.markFailed(session);
                log.warn("Could not schedule post-load checks for player {}", player);
            }
        }).whenComplete((ignored, failure) -> {
            if (failure != null) {
                loadCoordinator.markFailed(sessionFor(loadResult));
            }
        });
    }

    /** Unlocks campaigns and quests in the player context before completing readiness. */
    private void finishPlayerLoad(
            PlayerDataLoadResult loadResult,
            PlayerLoadCoordinator.Session session
    ) {
        UUID player = loadResult.player();
        boolean completed;
        try {
            completed = loadCoordinator.completePostLoad(session, () -> {
                campaignUnlocks.unlockEligibleCampaigns(player);
                questUnlocks.unlockEligible(player);
            });
        } catch (RuntimeException failure) {
            loadCoordinator.markFailed(session);
            log.error("Could not finish post-load checks for player {}", player, failure);
            return;
        }
        if (completed) {
            try {
                eventPublisher.publish(new PlayerLoadedEvent(player, session.generation()));
            } catch (RuntimeException failure) {
                log.warn("Could not announce completed player load for {}", player, failure);
            }
        }
    }

    /** Preserves the load's generation when reporting a delayed success or failure. */
    private PlayerLoadCoordinator.Session sessionFor(PlayerDataLoadResult loadResult) {
        return new PlayerLoadCoordinator.Session(loadResult.player(), loadResult.generation());
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
