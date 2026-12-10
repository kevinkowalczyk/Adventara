package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.AchievementCache;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.database.AchievementDaoJooqImpl;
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
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Import({
        DatabaseIntegrationTestConfig.class,
        PlayerDataCache.class,
        PlayerLoadCoordinator.class,
        SkillCache.class,
        QuestProgressCache.class,
        QuestStatusCache.class,
        CampaignCache.class,
        PlayerDiscoveryCache.class,
        SkillPersistenceService.class,
        QuestProgressPersistenceService.class,
        QuestStatusPersistenceService.class,
        CampaignPersistenceService.class,
        PlayerDiscoveryPersistenceService.class,
        AchievementDaoJooqImpl.class,
        AchievementCache.class,
        AchievementPersistenceService.class,
        EncounterCache.class,
        EncounterPersistenceService.class,
        PlayerDataPersistenceService.class
})
public class PlayerDataIntegrationTestConfig {

    @Bean
    @Profile("player-data-persistence-test")
    public EncounterSessionTermination encounters() {
        return EncounterTestSupport.noActiveEncounters();
    }

    @Bean
    public DatabaseWorker databaseWorker() {
        return DatabaseWorkers.inline();
    }

}
