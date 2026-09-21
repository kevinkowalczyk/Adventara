package de.htwsaar.stl.questplugin.testsupport;

import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCacheImpl;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.persistence.CampaignPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.PlayerDiscoveryCacheImpl;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.questplugin.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.questplugin.playerdata.persistence.PlayerDataPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCacheImpl;
import de.htwsaar.stl.questplugin.progress.cache.persistence.QuestProgressPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.SkillCacheImpl;
import de.htwsaar.stl.questplugin.skills.infrastructure.cache.persistence.SkillPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCacheImpl;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceServiceImpl;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.concurrent.Executor;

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
        PlayerDataPersistenceServiceImpl.class
})
public class PlayerDataIntegrationTestConfig {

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
}
