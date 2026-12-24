package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.QuestPlayerLoadParticipantAdapter;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.adapter.CampaignPlayerLoadParticipantAdapter;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.adapter.AchievementPlayerLoadParticipantAdapter;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter.EncounterPlayerSessionEndParticipantAdapter;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.application.model.LoginResult;
import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerLoginService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import java.util.List;
import java.util.UUID;

/**
 * The real player-data lifecycle (coordinator, persistence, loader, login service) wired to two
 * {@link FakePlayerDataPart}s and recording collaborators, so tests only state what is special
 * about them.
 *
 * <p>Database work runs inline by default; use {@link #withManualDatabase} to step through it.
 * Player tasks (the unlock after a join) wait for {@code scheduler.runPlayerTasks()}.</p>
 */
public final class PlayerDataLifecycleFixture {

    public final FakePlayerDataPart quests = new FakePlayerDataPart();
    public final FakePlayerDataPart skills = new FakePlayerDataPart();

    public final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();
    public final PlayerDataCache dirtyFlags = new PlayerDataCache();
    public final QueuedPlayerTaskScheduler scheduler = new QueuedPlayerTaskScheduler();
    public final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();

    public final QuestStatusInitializer questStatuses = mock(QuestStatusInitializer.class);
    public final QuestUnlockUseCase questUnlocks = mock(QuestUnlockUseCase.class);
    public final CampaignStatusInitializer campaignStatuses = mock(CampaignStatusInitializer.class);
    public final CampaignUnlockUseCase campaignUnlocks = mock(CampaignUnlockUseCase.class);
    public final AchievementLoadCompletion achievements = mock(AchievementLoadCompletion.class);

    public final PlayerDataPersistenceService persistence;
    public final PlayerDataLoader loader;
    public final PlayerLoginService logins;

    private PlayerDataLifecycleFixture(DatabaseWorker worker) {
        persistence = new PlayerDataPersistenceService(
                coordinator,
                List.of(quests, skills),
                List.of(new EncounterPlayerSessionEndParticipantAdapter(EncounterTestSupport.noActiveEncounters())),
                dirtyFlags,
                worker);
        loader = new PlayerDataLoader(events, scheduler, coordinator, List.of(
                new CampaignPlayerLoadParticipantAdapter(campaignStatuses, campaignUnlocks),
                new QuestPlayerLoadParticipantAdapter(questStatuses, questUnlocks),
                new AchievementPlayerLoadParticipantAdapter(achievements)));
        logins = new PlayerLoginService(coordinator, persistence, loader);
    }

    /** Database work runs inline on the calling thread. */
    public static PlayerDataLifecycleFixture create() {
        return new PlayerDataLifecycleFixture(DatabaseWorkers.inline());
    }

    /** Database work waits in the given executor until the test runs it. */
    public static PlayerDataLifecycleFixture withManualDatabase(ManualExecutor database) {
        return new PlayerDataLifecycleFixture(DatabaseWorkers.manual(database));
    }

    // ------------------------------------------------------------ typical starting points

    /** Pre-login finished: data is loaded, the player has not joined yet. */
    public void loadedLogin(UUID player) {
        if (logins.loadBeforeJoin(player) != LoginResult.LOADED) {
            throw new IllegalStateException("login of " + player + " did not load");
        }
    }

    /** Pre-login, join and unlock finished: the player is in the world and {@code READY}. */
    public PlayerLoadCoordinator.Session onlinePlayer(UUID player) {
        loadedLogin(player);
        logins.join(player);
        scheduler.runPlayerTasks();
        return coordinator.currentSession(player).orElseThrow();
    }

    /** The player left; the logout's save and unload ran. */
    public void leave(UUID player) {
        persistence.saveAndRemove(player).join();
    }

    public PlayerDataReadinessState readiness(UUID player) {
        return coordinator.getReadiness(player).state();
    }
}
