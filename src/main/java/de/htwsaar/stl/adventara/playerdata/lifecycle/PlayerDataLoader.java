package de.htwsaar.stl.adventara.playerdata.lifecycle;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.Collection;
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

    private final QuestStatusService statusService;
    private final PlatformTaskScheduler taskScheduler;
    private final QuestLifecycleService lifecycleService;
    private final CampaignService campaignService;
    private final CampaignLifecycleService campaignLifecycleService;

    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final AchievementService achievementService;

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

                    return playerDataPersistenceService.continueLoad(loadResult, () -> {
                        if (!playerDataPersistenceService.isCurrent(loadResult)) {
                            return;
                        }

                        Collection<Quest> missing = statusService.findMissingQuests(player);

                        if (!missing.isEmpty()) {
                            statusService.addMissingQuests(player, missing);
                        }

                        Collection<Campaign> missingCampaigns =
                                campaignService.findMissingCampaigns(player);
                        if (!missingCampaigns.isEmpty()) {
                            campaignService.addMissingCampaigns(player, missingCampaigns);
                        }

                        playerDataPersistenceService.applyIfCurrent(
                                loadResult, () -> achievementService.completeLoad(player));

                        taskScheduler.executeForPlayer(player, () -> {
                            if (playerDataPersistenceService.isCurrent(loadResult)) {
                                campaignLifecycleService.unlockEligibleCampaigns(player);
                                lifecycleService.unlockQuests(player);
                            }
                        });
                    });
                }).exceptionally(ex -> {
                    log.error("Could not load player data {}",
                            player,
                            ex
                    );
                    return null;
                });
    }

    @PreDestroy
    public void unregisterEventHandlers() {
        eventSubscriptions.unregister(this);
    }
}
