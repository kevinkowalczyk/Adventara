package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCacheImpl;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDaoJooqImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCacheImpl;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCacheImpl;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCacheImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCacheImpl;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceServiceImpl;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCacheImpl;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceServiceImpl;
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
