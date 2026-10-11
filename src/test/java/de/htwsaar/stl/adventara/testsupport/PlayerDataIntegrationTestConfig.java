package de.htwsaar.stl.adventara.testsupport;

import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import de.htwsaar.stl.adventara.achievement.infrastructure.database.AchievementDaoJooqImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCacheImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceServiceImpl;
import de.htwsaar.stl.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceServiceImpl;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataPersistenceServiceImpl;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCacheImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCacheImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceServiceImpl;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCacheImpl;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceServiceImpl;
import java.util.concurrent.Executor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Import({
        DatabaseIntegrationTestConfig.class,
        PlayerDataCacheImpl.class,
        PlayerLoadCoordinator.class,
        SkillCacheImpl.class,
        QuestProgressCacheImpl.class,
        QuestStatusCacheImpl.class,
        CampaignCacheImpl.class,
        PlayerDiscoveryCacheImpl.class,
        SkillPersistenceServiceImpl.class,
        QuestProgressPersistenceServiceImpl.class,
        QuestStatusPersistenceServiceImpl.class,
        CampaignPersistenceServiceImpl.class,
        PlayerDiscoveryPersistenceServiceImpl.class,
        AchievementDaoJooqImpl.class,
        AchievementCacheImpl.class,
        AchievementPersistenceService.class,
        EncounterCacheImpl.class,
        EncounterPersistenceServiceImpl.class,
        PlayerDataPersistenceServiceImpl.class
})
public class PlayerDataIntegrationTestConfig {

    @Bean
    @Profile("player-data-persistence-test")
    public EncounterSessionTermination encounters() {
        return EncounterTestSupport.noActiveEncounters();
    }

    @Bean
    @Qualifier("skillExecutor")
    public Executor skillExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("progressExecutor")
    public Executor progressExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("statusExecutor")
    public Executor statusExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("playerDataExecutor")
    public Executor playerDataExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("campaignExecutor")
    public Executor campaignExecutor() {
        return Runnable::run;
    }

    @Bean
    @Qualifier("discoveryExecutor")
    public Executor playerDiscoveryExecutor() {
        return Runnable::run;
    }
    @Bean
    @Qualifier("encounterExecutor")
    public Executor encounterExecutor() {
        return Runnable::run;
    }

}
