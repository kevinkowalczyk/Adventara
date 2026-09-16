package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.CampaignLifecycleService;
import com.google.common.eventbus.EventBus;
import com.google.common.eventbus.Subscribe;
import de.htwsaar.stl.questplugin.MainThreadExecutor;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlayerDataLoader {

    private final QuestStatusService statusService;
    private final MainThreadExecutor mainThreadExecutor;
    private final QuestLifecycleService lifecycleService;
    private final CampaignService campaignService;
    private final CampaignLifecycleService campaignLifecycleService;

    private final PlayerDataPersistenceService playerDataPersistenceService;
    private final EventBus eventBus;

    @PostConstruct
    public void init() {
        eventBus.register(this);
    }

    @PreDestroy
    public void destroy() {
        eventBus.unregister(this);
    }

    @Subscribe
    private void onPlayerJoin(PlayerJoinedEvent event) {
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

                        mainThreadExecutor.execute(() -> {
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
}
