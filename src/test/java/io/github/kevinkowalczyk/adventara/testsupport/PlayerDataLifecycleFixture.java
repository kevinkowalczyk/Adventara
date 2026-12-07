package io.github.kevinkowalczyk.adventara.testsupport;

import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.application.model.PreparedLogin;
import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerLoginService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;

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
    public final PlayerDataCache dirtyFlags = new PlayerDataCacheImpl();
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

    private PlayerDataLifecycleFixture(Executor database) {
        persistence = new PlayerDataPersistenceServiceImpl(
                coordinator,
                List.of(quests, skills),
                EncounterTestSupport.noActiveEncounters(),
                dirtyFlags,
                database);
        loader = new PlayerDataLoader(
                events,
                questStatuses,
                scheduler,
                questUnlocks,
                campaignStatuses,
                campaignUnlocks,
                persistence,
                coordinator,
                achievements);
        logins = new PlayerLoginService(coordinator, persistence, loader);
    }

    /** Database work runs inline on the calling thread. */
    public static PlayerDataLifecycleFixture create() {
        return new PlayerDataLifecycleFixture(Runnable::run);
    }

    /** Database work waits in the given executor until the test runs it. */
    public static PlayerDataLifecycleFixture withManualDatabase(ManualExecutor database) {
        return new PlayerDataLifecycleFixture(database);
    }

    // ------------------------------------------------------------ typical starting points

    /** Pre-login finished: data is loaded, the player has not joined yet. */
    public PreparedLogin loadedLogin(UUID player) {
        PreparedLogin login = logins.begin(player);
        logins.prepareLogin(login).join();
        return login;
    }

    /** Pre-login, join and unlock finished: the player is in the world and {@code READY}. */
    public PlayerLoadCoordinator.Session onlinePlayer(UUID player) {
        PreparedLogin login = loadedLogin(player);
        logins.join(player);
        scheduler.runPlayerTasks();
        return session(login);
    }

    /** The player left; the logout's save and unload ran. */
    public void leave(UUID player) {
        persistence.saveAndRemove(player).join();
    }

    public PlayerDataReadinessState readiness(UUID player) {
        return coordinator.getReadiness(player).state();
    }

    public static PlayerLoadCoordinator.Session session(PreparedLogin login) {
        return new PlayerLoadCoordinator.Session(login.player(), login.generation());
    }
}
