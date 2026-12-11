package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import java.util.List;

/**
 * The real player-data persistence stack (every cache, every persistence service and the
 * {@link PlayerDataPersistenceService}) on top of a {@link TestDatabase}, wired by hand.
 *
 * <pre>{@code
 * @RegisterExtension
 * final TestDatabase database = TestDatabase.inMemory();
 * private final PlayerDataPersistenceFixture fixture = PlayerDataPersistenceFixture.create(database);
 * }</pre>
 *
 * Database work runs inline by default; pass another {@link DatabaseWorker} through
 * {@link #builder(TestDatabase)} to step through it or to use a real worker thread.
 */
public final class PlayerDataPersistenceFixture {

    public final TestDaos daos;
    public final DatabaseWorker worker;

    public final PlayerDataCache playerData = new PlayerDataCache();
    public final PlayerLoadCoordinator coordinator = new PlayerLoadCoordinator();

    public final SkillCache skillCache = new SkillCache(playerData);
    public final QuestStatusCache questStatusCache = new QuestStatusCache(playerData);
    public final QuestProgressCache questProgressCache = new QuestProgressCache(playerData);
    public final CampaignCache campaignCache = new CampaignCache(playerData);
    public final PlayerDiscoveryCache discoveryCache = new PlayerDiscoveryCache(playerData);
    public final AchievementCache achievementCache = new AchievementCache(playerData);
    public final EncounterCache encounterCache = new EncounterCache(playerData);

    public final SkillPersistenceService skills;
    public final QuestStatusPersistenceService questStatuses;
    public final QuestProgressPersistenceService questProgress;
    public final CampaignPersistenceService campaigns;
    public final PlayerDiscoveryPersistenceService discoveries;
    public final AchievementPersistenceService achievements;
    public final EncounterPersistenceService encounters;

    public final PlayerDataPersistenceService persistence;

    private PlayerDataPersistenceFixture(Builder builder) {
        daos = new TestDaos(builder.database);
        worker = builder.worker;
        skills = new SkillPersistenceService(skillCache, daos.skills, worker);
        questStatuses = new QuestStatusPersistenceService(questStatusCache, daos.questStatuses, worker);
        questProgress = new QuestProgressPersistenceService(daos.questProgress, questProgressCache, worker);
        campaigns = new CampaignPersistenceService(campaignCache, daos.campaigns, worker);
        discoveries = new PlayerDiscoveryPersistenceService(discoveryCache, daos.exploration, worker);
        achievements = new AchievementPersistenceService(achievementCache, daos.achievements, worker);
        encounters = new EncounterPersistenceService(encounterCache, daos.encounters, worker);
        persistence = new PlayerDataPersistenceService(
                coordinator, parts(), builder.encounterSessions, playerData, worker);
    }

    /** The whole stack with inline database work and no active encounters. */
    public static PlayerDataPersistenceFixture create(TestDatabase database) {
        return builder(database).build();
    }

    public static Builder builder(TestDatabase database) {
        return new Builder(database);
    }

    /** Every {@link PlayerDataPart}, in the order the former Spring test configuration registered them. */
    public List<PlayerDataPart> parts() {
        return List.of(skills, questProgress, questStatuses, campaigns, discoveries, achievements, encounters);
    }

    public static final class Builder {

        private final TestDatabase database;
        private DatabaseWorker worker = DatabaseWorkers.inline();
        private EncounterSessionTermination encounterSessions = EncounterTestSupport.noActiveEncounters();

        private Builder(TestDatabase database) {
            this.database = database;
        }

        public Builder worker(DatabaseWorker worker) {
            this.worker = worker;
            return this;
        }

        public Builder encounterSessions(EncounterSessionTermination encounterSessions) {
            this.encounterSessions = encounterSessions;
            return this;
        }

        public PlayerDataPersistenceFixture build() {
            return new PlayerDataPersistenceFixture(this);
        }
    }
}
