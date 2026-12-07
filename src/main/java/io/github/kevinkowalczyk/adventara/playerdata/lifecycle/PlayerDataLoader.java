package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLoadedEvent;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Brings a connecting player's data into a usable state in three phases.
 *
 * <ol>
 *   <li><b>Load</b> (pre-login, database executor): read all player-data parts and publish them to
 *       the caches; see {@link PlayerDataPersistenceService#load}.</li>
 *   <li><b>Reconcile</b> (pre-login, database executor, queued behind the load): create missing
 *       quest and campaign statuses for definitions added since the last login and finish the
 *       achievement load; see {@link #reconcile}.</li>
 *   <li><b>Unlock</b> (after the join, player context): unlock eligible campaigns and quests, mark
 *       the login {@code READY} and publish {@link PlayerLoadedEvent}; see {@link #completeJoin}.</li>
 * </ol>
 *
 * <p>Phases 1 and 2 finish while the client still waits in the login screen. Phase 3 needs the
 * player in the world, because unlocks may message the player. Every phase first checks that its
 * login is still current, so a newer login silently drops the older chain.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDataLoader {

    /**
     * How long a loaded login waits for the join. Covers logins that another plugin or the server
     * denies after pre-login, and connections that drop before entering the world.
     */
    public static final Duration JOIN_GRACE_PERIOD = Duration.ofSeconds(60);

    private final DomainEventPublisher eventPublisher;
    private final QuestStatusInitializer questStatusInitializer;
    private final PlatformTaskScheduler taskScheduler;
    private final QuestUnlockUseCase questUnlocks;
    private final CampaignStatusInitializer campaignStatusInitializer;
    private final CampaignUnlockUseCase campaignUnlocks;
    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final PlayerLoadCoordinator loadCoordinator;
    private final AchievementLoadCompletion achievementLoadCompletion;

    /**
     * Phase 2: initializes statuses for definitions added since the last login.
     *
     * <p>Skips silently if the login is no longer current; callers check
     * {@link PlayerDataPersistenceService#isCurrent} afterwards.</p>
     *
     * @return completes after the statuses were stored, or with the failure that prevented it
     */
    public CompletableFuture<Void> reconcile(PlayerDataLoadResult loadResult) {
        UUID player = loadResult.player();
        return playerDataPersistenceService.continueLoad(loadResult, () -> {
            questStatusInitializer.initializeMissing(player);
            campaignStatusInitializer.initializeMissing(player);
            playerDataPersistenceService.applyIfCurrent(
                    loadResult, () -> achievementLoadCompletion.completeLoad(player));
        });
    }

    /**
     * Runs {@code giveUp} once {@link #JOIN_GRACE_PERIOD} has passed. The callback must itself
     * ignore a login that joined meanwhile.
     */
    public void awaitJoin(Runnable giveUp) {
        taskScheduler.scheduleAsync(JOIN_GRACE_PERIOD, giveUp);
    }

    /**
     * Phase 3 entry point: moves the pending login online and schedules the unlock checks in the
     * player's context.
     *
     * @param player the player who just entered the world
     * @return the login that went online, or empty if there was no pending login to continue
     */
    public Optional<PlayerLoadCoordinator.Session> completeJoin(UUID player) {
        Optional<PlayerLoadCoordinator.Session> activated = loadCoordinator.activate(player);
        activated.ifPresent(session -> {
            boolean scheduled = taskScheduler.executeForPlayer(player, () -> unlock(session));
            if (!scheduled) {
                loadCoordinator.markFailed(session);
                log.warn("Could not schedule post-load checks for player {}", player);
            }
        });
        return activated;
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
}
