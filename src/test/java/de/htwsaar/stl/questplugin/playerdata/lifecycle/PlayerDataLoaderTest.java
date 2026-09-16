package de.htwsaar.stl.questplugin.playerdata.lifecycle;

import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.MainThreadExecutor;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceService;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.*;

class PlayerDataLoaderTest {

    @Test
    void currentLoad_ShouldInitializeMissingCampaigns() {
        UUID player = UUID.randomUUID();
        EventBus eventBus = new EventBus();
        QuestStatusService statusService = mock(QuestStatusService.class);
        QuestLifecycleService lifecycleService = mock(QuestLifecycleService.class);
        CampaignService campaignService = mock(CampaignService.class);
        CampaignLifecycleService campaignLifecycleService = mock(CampaignLifecycleService.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, 1, true);
        Campaign missingCampaign = new Campaign();
        missingCampaign.setId("main_story");
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(result));
        when(persistenceService.isCurrent(result)).thenReturn(true);
        when(persistenceService.continueLoad(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return CompletableFuture.completedFuture(null);
        });
        when(statusService.findMissingQuests(player)).thenReturn(List.of());
        when(campaignService.findMissingCampaigns(player)).thenReturn(List.of(missingCampaign));

        PlayerDataLoader loader = new PlayerDataLoader(
                statusService,
                Runnable::run,
                lifecycleService,
                campaignService,
                campaignLifecycleService,
                persistenceService,
                eventBus
        );
        loader.init();

        eventBus.post(new PlayerJoinedEvent(player));

        verify(campaignService).addMissingCampaigns(player, List.of(missingCampaign));
        verify(campaignLifecycleService).unlockEligibleCampaigns(player);
        verify(lifecycleService).unlockQuests(player);
        loader.destroy();
    }

    @Test
    void staleLoad_ShouldNotRunPostLoadActions() {
        UUID player = UUID.randomUUID();
        EventBus eventBus = new EventBus();
        QuestStatusService statusService = mock(QuestStatusService.class);
        QuestLifecycleService lifecycleService = mock(QuestLifecycleService.class);
        CampaignService campaignService = mock(CampaignService.class);
        CampaignLifecycleService campaignLifecycleService = mock(CampaignLifecycleService.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        PlayerDataLoadResult staleResult = new PlayerDataLoadResult(player, 1, false);
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(staleResult));

        PlayerDataLoader loader = new PlayerDataLoader(
                statusService,
                Runnable::run,
                lifecycleService,
                campaignService,
                campaignLifecycleService,
                persistenceService,
                eventBus
        );
        loader.init();

        eventBus.post(new PlayerJoinedEvent(player));

        verify(persistenceService, never()).continueLoad(any(), any());
        verifyNoInteractions(
                statusService,
                lifecycleService,
                campaignService,
                campaignLifecycleService
        );
        loader.destroy();
    }

    @Test
    void rejoinBeforeMainThreadCallback_ShouldSuppressUnlock() {
        UUID player = UUID.randomUUID();
        EventBus eventBus = new EventBus();
        QueuedMainThreadExecutor mainThreadExecutor = new QueuedMainThreadExecutor();
        QuestStatusService statusService = mock(QuestStatusService.class);
        QuestLifecycleService lifecycleService = mock(QuestLifecycleService.class);
        CampaignService campaignService = mock(CampaignService.class);
        CampaignLifecycleService campaignLifecycleService = mock(CampaignLifecycleService.class);
        PlayerDataPersistenceService persistenceService = mock(PlayerDataPersistenceService.class);
        PlayerDataLoadResult result = new PlayerDataLoadResult(player, 1, true);
        when(persistenceService.load(player)).thenReturn(CompletableFuture.completedFuture(result));
        when(persistenceService.isCurrent(result)).thenReturn(true, true, false);
        when(statusService.findMissingQuests(player)).thenReturn(List.of());
        when(campaignService.findMissingCampaigns(player)).thenReturn(List.of());
        when(persistenceService.continueLoad(eq(result), any())).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(1).run();
            return CompletableFuture.completedFuture(null);
        });

        PlayerDataLoader loader = new PlayerDataLoader(
                statusService,
                mainThreadExecutor,
                lifecycleService,
                campaignService,
                campaignLifecycleService,
                persistenceService,
                eventBus
        );
        loader.init();

        eventBus.post(new PlayerJoinedEvent(player));
        mainThreadExecutor.runNext();

        verify(lifecycleService, never()).unlockQuests(player);
        verify(campaignLifecycleService, never()).unlockEligibleCampaigns(player);
        loader.destroy();
    }

    private static final class QueuedMainThreadExecutor implements MainThreadExecutor {
        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public void execute(Runnable task) {
            tasks.add(task);
        }

        void runNext() {
            tasks.remove().run();
        }
    }
}
