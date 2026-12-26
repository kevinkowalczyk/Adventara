package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.adapter.EncounterPlayerSessionEndParticipantAdapter;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.cache.CampaignLogCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.log.persistence.CampaignLogPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerSessionEndParticipant;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.playerdata.persistence.PlayerDataPart;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence.QuestLogPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import java.util.ArrayList;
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
    public final QuestLogCache questLogCache = new QuestLogCache(playerData);
    public final CampaignLogCache campaignCache = new CampaignLogCache(playerData);
    public final PlayerDiscoveryCache discoveryCache = new PlayerDiscoveryCache(playerData);
    public final AchievementCache achievementCache = new AchievementCache(playerData);
    public final EncounterCache encounterCache = new EncounterCache(playerData);

    public final SkillPersistenceService skills;
    public final QuestLogPersistenceService questLogs;
    public final CampaignLogPersistenceService campaigns;
    public final PlayerDiscoveryPersistenceService discoveries;
    public final AchievementPersistenceService achievements;
    public final EncounterPersistenceService encounters;

    /** Tests may add participants before a session ends. */
    public final List<PlayerSessionEndParticipant> sessionEndParticipants = new ArrayList<>();

    public final PlayerDataPersistenceService persistence;

    private PlayerDataPersistenceFixture(Builder builder) {
        daos = new TestDaos(builder.database);
        worker = builder.worker;
        skills = new SkillPersistenceService(skillCache, daos.skills,
                new DatabaseTransactions(builder.database.dsl(), worker), worker);
        questLogs = new QuestLogPersistenceService(questLogCache, daos.questStatuses, daos.questProgress,
                daos.rewardClaims,
                new DatabaseTransactions(builder.database.dsl(), worker), worker);
        campaigns = new CampaignLogPersistenceService(campaignCache, daos.campaigns,
                new DatabaseTransactions(builder.database.dsl(), worker), worker);
        discoveries = new PlayerDiscoveryPersistenceService(discoveryCache, daos.exploration,
                new DatabaseTransactions(builder.database.dsl(), worker), worker);
        achievements = new AchievementPersistenceService(achievementCache, daos.achievements, worker);
        encounters = new EncounterPersistenceService(encounterCache, daos.encounters, worker);
        sessionEndParticipants.add(new EncounterPlayerSessionEndParticipantAdapter(builder.encounterSessions));
        persistence = new PlayerDataPersistenceService(
                coordinator, parts(),
                sessionEndParticipants, playerData, worker);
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
        return List.of(skills, questLogs, campaigns, discoveries, achievements, encounters);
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
